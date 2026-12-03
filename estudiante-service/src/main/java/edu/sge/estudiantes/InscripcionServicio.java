package edu.sge.estudiantes;

import edu.sge.estudiantes.clientes.AuthCliente;
import edu.sge.estudiantes.clientes.FacturacionCliente;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lógica de negocio de la INSCRIPCIÓN.
 *
 * Aprobar una solicitud dispara 3 pasos en 3 microservicios distintos:
 *   1. estudiante-service  : crea el estudiante y su matrícula (SP en transacción)
 *   2. auth-service        : crea su usuario (usuario = matrícula, clave = cédula sin guiones)
 *   3. facturacion-service : genera la factura de inscripción + carnet
 */
@Service
public class InscripcionServicio {

    private static final Logger log = LoggerFactory.getLogger(InscripcionServicio.class);

    private final EstudianteRepositorio repo;
    private final AuthCliente auth;
    private final FacturacionCliente facturacion;

    public InscripcionServicio(EstudianteRepositorio repo, AuthCliente auth, FacturacionCliente facturacion) {
        this.repo = repo;
        this.auth = auth;
        this.facturacion = facturacion;
    }

    public Map<String, Object> aprobar(int solicitudId) {
        // 1. Crear el estudiante (stored procedure con transacción)
        Map<String, Object> est = repo.aprobarSolicitud(solicitudId);
        String matricula = (String) est.get("matricula");
        List<String> avisos = new ArrayList<>();

        // 2. Crear la cuenta de acceso en auth-service
        Map<String, Object> usuario = new LinkedHashMap<>();
        usuario.put("usuario", matricula);
        usuario.put("clave", ((String) est.get("cedula")).replace("-", ""));
        usuario.put("nombreCompleto", est.get("nombre") + " " + est.get("apellido"));
        usuario.put("correo", est.get("correo"));
        usuario.put("rol", "ESTUDIANTE");
        usuario.put("estudianteId", est.get("id"));
        try {
            auth.crearUsuario(usuario);
        } catch (Exception e) {
            log.warn("No se pudo crear el usuario de {}", matricula, e);
            avisos.add("No se pudo crear el usuario (auth-service no disponible).");
        }

        // 3. Generar la factura de inscripción en facturacion-service
        Map<String, Object> factura = null;
        try {
            factura = facturacion.crearFactura(Map.of(
                    "estudianteId", est.get("id"),
                    "descripcion", "Inscripción de nuevo ingreso",
                    "lineas", List.of(Map.of("concepto", "INS", "cantidad", 1),
                                      Map.of("concepto", "CARNET", "cantidad", 1))));
        } catch (Exception e) {
            log.warn("No se pudo generar la factura de {}", matricula, e);
            avisos.add("No se pudo generar la factura (facturacion-service no disponible).");
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("estudiante", est);
        resp.put("usuario", matricula);
        resp.put("claveInicial", "Cédula sin guiones");
        resp.put("factura", factura);
        resp.put("avisos", avisos);
        return resp;
    }
}
