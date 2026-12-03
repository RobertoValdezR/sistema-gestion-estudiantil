package edu.sge.academico;

import edu.sge.comun.ReglaNegocioException;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reglas de la SELECCIÓN DE MATERIAS (aquí se comunican dos microservicios):
 *
 *  1. Pregunta a facturacion-service si el estudiante tiene la INSCRIPCIÓN PAGADA.
 *  2. El stored procedure valida cupo, periodo activo y que no repita la materia.
 *  3. Pide a facturacion-service una factura por los CRÉDITOS de la materia.
 */
@Service
public class SeleccionServicio {

    private final AcademicoRepositorio repo;
    private final FacturacionCliente facturacion;

    public SeleccionServicio(AcademicoRepositorio repo, FacturacionCliente facturacion) {
        this.repo = repo;
        this.facturacion = facturacion;
    }

    public Map<String, Object> inscribir(int estudianteId, int seccionId) {
        Map<String, Object> cuenta = facturacion.estadoCuenta(estudianteId);
        if (!Boolean.TRUE.equals(cuenta.get("inscripcionPagada"))) {
            throw new ReglaNegocioException("Debes tener pagada la factura de inscripción para seleccionar materias. "
                    + "Balance pendiente: RD$ " + cuenta.get("balance"));
        }

        Map<String, Object> seleccion = repo.inscribir(estudianteId, seccionId);

        int creditos = ((Number) seleccion.get("creditos")).intValue();
        String materia = seleccion.get("materiaCodigo") + " " + seleccion.get("materiaNombre");
        Map<String, Object> factura = facturacion.crearFactura(Map.of(
                "estudianteId", estudianteId,
                "descripcion", "Créditos " + seleccion.get("periodo") + ": " + materia,
                "lineas", List.of(Map.of("concepto", "CRED", "cantidad", creditos,
                        "descripcion", creditos + " créditos de " + materia))));

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("seleccion", seleccion);
        resp.put("factura", factura);
        return resp;
    }
}
