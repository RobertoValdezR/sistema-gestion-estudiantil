package edu.sge.academico;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * SECCIONES (materia ofertada en un periodo con maestro, aula, horario y cupo).
 *
 *  GET  /api/academico/secciones?periodoId=      todas o de un periodo
 *  GET  /api/academico/secciones/disponibles     las del periodo ACTIVO (para seleccionar)
 *  GET  /api/academico/secciones/{id}
 *  GET  /api/academico/secciones/{id}/estudiantes  (ADMIN) inscritos, para publicar notas
 *  POST / PUT / DELETE                            (ADMIN)
 */
@RestController
@RequestMapping("/api/academico/secciones")
public class SeccionController {

    private final AcademicoRepositorio repo;

    public SeccionController(AcademicoRepositorio repo) {
        this.repo = repo;
    }

    public record SeccionRequest(@NotNull Integer materiaId, @NotNull Integer periodoId, @NotNull Integer maestroId,
                                 @NotNull Integer aulaId, @NotBlank String numero, @NotBlank String horario,
                                 @NotNull @Positive Integer cupo, Boolean activo) {
    }

    @GetMapping
    public List<Map<String, Object>> listar(@RequestParam(required = false) Integer periodoId) {
        return repo.secciones(periodoId);
    }

    @GetMapping("/disponibles")
    public List<Map<String, Object>> disponibles() {
        var activo = repo.periodoActivo();
        if (activo.isEmpty()) return List.of();
        Integer periodoId = (Integer) activo.get(0).get("id");
        return repo.secciones(periodoId).stream().filter(s -> Boolean.TRUE.equals(s.get("activo"))).toList();
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtener(@PathVariable int id) {
        return repo.seccion(id);
    }

    @GetMapping("/{id}/estudiantes")
    public List<Map<String, Object>> estudiantes(@PathVariable int id) {
        return repo.estudiantesDeSeccion(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@Valid @RequestBody SeccionRequest r) {
        return repo.insertarSeccion(r.materiaId(), r.periodoId(), r.maestroId(), r.aulaId(), r.numero(), r.horario(), r.cupo());
    }

    @PutMapping("/{id}")
    public Map<String, Object> actualizar(@PathVariable int id, @Valid @RequestBody SeccionRequest r) {
        return repo.actualizarSeccion(id, r.materiaId(), r.periodoId(), r.maestroId(), r.aulaId(), r.numero(), r.horario(), r.cupo(),
                r.activo() == null || r.activo());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable int id) {
        repo.eliminarSeccion(id);
    }
}
