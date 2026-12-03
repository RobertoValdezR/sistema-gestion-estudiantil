package edu.sge.ia;

import edu.sge.comun.SpEjecutor;
import edu.sge.ia.clientes.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Reúne la INFORMACIÓN que la IA necesita para responder.
 *
 * Consulta a los otros 5 microservicios (Feign) y a la base de conocimiento:
 *   - Institucional: procesos (base de conocimiento), recintos, periodo activo,
 *     secciones disponibles, precios, anuncios y calendario.
 *   - Del estudiante (si es estudiante): sus datos, materias, notas, índice, balance y facturas.
 * Si algún servicio está caído, esa parte se omite y la IA sigue funcionando.
 */
@Service
public class ContextoServicio {

    private static final Logger log = LoggerFactory.getLogger(ContextoServicio.class);

    private final SpEjecutor sp;
    private final AcademicoCliente academico;
    private final NotasCliente notas;
    private final FacturacionCliente facturacion;
    private final AnunciosCliente anuncios;
    private final EstudianteCliente estudiantes;

    public ContextoServicio(SpEjecutor sp, AcademicoCliente academico, NotasCliente notas, FacturacionCliente facturacion,
                            AnunciosCliente anuncios, EstudianteCliente estudiantes) {
        this.sp = sp;
        this.academico = academico;
        this.notas = notas;
        this.facturacion = facturacion;
        this.anuncios = anuncios;
        this.estudiantes = estudiantes;
    }

    /** Preguntas y respuestas oficiales (tabla ia.BaseConocimiento). */
    public String baseConocimiento() {
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> f : sp.lista("ia.sp_Conocimiento_Listar")) {
            if (!Boolean.TRUE.equals(f.get("activo"))) continue;
            sb.append("- [").append(f.get("categoria")).append("] ").append(f.get("pregunta"))
              .append("\n  ").append(f.get("respuesta")).append('\n');
        }
        return sb.toString();
    }

    public Map<String, String> institucional() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("Recintos", seguro("recintos", academico::recintos));
        datos.put("Periodo activo para selección", seguro("periodo", academico::periodoActivo));
        datos.put("Secciones disponibles en el periodo activo", seguro("secciones", academico::seccionesDisponibles));
        datos.put("Conceptos y precios", seguro("conceptos", facturacion::conceptos));
        datos.put("Anuncios vigentes", seguro("anuncios", anuncios::vigentes));
        datos.put("Calendario académico (próximos eventos)", seguro("eventos", anuncios::eventosProximos));
        return datos;
    }

    public Map<String, String> delEstudiante(int id) {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("Datos personales", seguro("estudiante", () -> estudiantes.estudiante(id)));
        datos.put("Materias seleccionadas (todas los periodos)", seguro("selecciones", () -> academico.selecciones(id)));
        datos.put("Calificaciones", seguro("notas", () -> notas.notas(id)));
        datos.put("Índice académico", seguro("indice", () -> notas.indice(id)));
        datos.put("Estado de cuenta", seguro("estado", () -> facturacion.estadoCuenta(id)));
        datos.put("Facturas", seguro("facturas", () -> facturacion.facturas(id)));
        return datos;
    }

    private static String seguro(String que, Supplier<String> llamada) {
        try {
            return llamada.get();
        } catch (Exception e) {
            log.warn("No se pudo obtener '{}' para el contexto de la IA: {}", que, e.getMessage());
            return "(no disponible en este momento)";
        }
    }
}
