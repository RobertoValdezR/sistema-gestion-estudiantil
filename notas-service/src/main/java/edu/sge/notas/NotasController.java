package edu.sge.notas;

import edu.sge.comun.ReglaNegocioException;
import edu.sge.comun.SpEjecutor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * CALIFICACIONES.
 *
 *  POST   /api/notas                          publicar nota (ADMIN). Valida con academico-service que esté inscrito.
 *  GET    /api/notas/estudiante/{id}          mis notas
 *  GET    /api/notas/estudiante/{id}/indice   mi índice académico
 *  GET    /api/notas/seccion/{id}             notas de una sección (ADMIN)
 *  PUT    /api/notas/{id}                     corregir nota (ADMIN)
 *  DELETE /api/notas/{id}                     (ADMIN)
 *
 * Nota final = 40% parcial + 60% final. El literal y el promedio los calcula SQL Server (columnas calculadas).
 */
@RestController
@RequestMapping("/api/notas")
public class NotasController {

    private final SpEjecutor sp;
    private final AcademicoCliente academico;

    public NotasController(SpEjecutor sp, AcademicoCliente academico) {
        this.sp = sp;
        this.academico = academico;
    }

    public record NotaRequest(@NotNull Integer estudianteId, @NotNull Integer seccionId,
                              @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal notaParcial,
                              @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal notaFinal) {
    }

    public record NotaUpdate(@NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal notaParcial,
                             @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal notaFinal) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> publicar(@Valid @RequestBody NotaRequest r) {
        // Datos de la sección vienen del microservicio académico
        Map<String, Object> seccion = academico.seccion(r.seccionId());
        boolean inscrito = academico.estudiantesDeSeccion(r.seccionId()).stream()
                .anyMatch(e -> r.estudianteId().equals(e.get("estudianteId")));
        if (!inscrito) {
            throw new ReglaNegocioException("El estudiante no está inscrito en esa sección.");
        }
        return sp.uno("notas.sp_Calificacion_Publicar", r.estudianteId(), r.seccionId(),
                seccion.get("periodo"), seccion.get("materiaCodigo"), seccion.get("materiaNombre"), seccion.get("creditos"),
                r.notaParcial(), r.notaFinal());
    }

    @GetMapping("/estudiante/{estudianteId}")
    public List<Map<String, Object>> deEstudiante(@PathVariable int estudianteId) {
        return sp.lista("notas.sp_Calificacion_PorEstudiante", estudianteId);
    }

    @GetMapping("/estudiante/{estudianteId}/indice")
    public Map<String, Object> indice(@PathVariable int estudianteId) {
        return sp.uno("notas.sp_Indice_Calcular", estudianteId);
    }

    @GetMapping("/seccion/{seccionId}")
    public List<Map<String, Object>> deSeccion(@PathVariable int seccionId) {
        return sp.lista("notas.sp_Calificacion_PorSeccion", seccionId);
    }

    @PutMapping("/{id}")
    public Map<String, Object> actualizar(@PathVariable int id, @Valid @RequestBody NotaUpdate r) {
        return sp.uno("notas.sp_Calificacion_Actualizar", id, r.notaParcial(), r.notaFinal());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable int id) {
        sp.ejecutar("notas.sp_Calificacion_Eliminar", id);
    }
}
