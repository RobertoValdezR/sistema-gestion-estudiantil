package edu.sge.academico;

import edu.sge.comun.ReglaNegocioException;
import edu.sge.comun.Sesion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * SELECCIÓN DE MATERIAS.
 *
 *  POST   /api/academico/selecciones                     inscribir una sección
 *  GET    /api/academico/selecciones/estudiante/{id}     mis materias (?periodoId=)
 *  DELETE /api/academico/selecciones/{id}                retirar materia
 *
 * Si quien llama es ESTUDIANTE se usa SIEMPRE su id del token (no puede inscribir a otro).
 */
@RestController
@RequestMapping("/api/academico/selecciones")
public class SeleccionController {

    private final AcademicoRepositorio repo;
    private final SeleccionServicio servicio;

    public SeleccionController(AcademicoRepositorio repo, SeleccionServicio servicio) {
        this.repo = repo;
        this.servicio = servicio;
    }

    public record SeleccionRequest(Integer estudianteId, @NotNull Integer seccionId) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> inscribir(@RequestHeader(value = Sesion.ROL, required = false) String rol,
                                         @RequestHeader(value = Sesion.ESTUDIANTE_ID, required = false) Integer miId,
                                         @Valid @RequestBody SeleccionRequest r) {
        Integer estudianteId = Sesion.esEstudiante(rol) ? miId : r.estudianteId();
        if (estudianteId == null) throw new ReglaNegocioException("Debe indicar el estudiante.");
        return servicio.inscribir(estudianteId, r.seccionId());
    }

    @GetMapping("/estudiante/{estudianteId}")
    public List<Map<String, Object>> deEstudiante(@PathVariable int estudianteId, @RequestParam(required = false) Integer periodoId) {
        return repo.seleccionesDe(estudianteId, periodoId);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> retirar(@RequestHeader(value = Sesion.ROL, required = false) String rol,
                                       @RequestHeader(value = Sesion.ESTUDIANTE_ID, required = false) Integer miId,
                                       @PathVariable int id) {
        Map<String, Object> sel = repo.seleccion(id);
        Sesion.verificarPropietario(rol, miId, sel.get("estudianteId"));
        return repo.retirar(id);
    }
}
