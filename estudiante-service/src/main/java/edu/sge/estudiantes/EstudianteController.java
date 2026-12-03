package edu.sge.estudiantes;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 *  GET    /api/estudiantes                     (ADMIN, CAJERO)
 *  GET    /api/estudiantes/{id}                (el propio estudiante, ADMIN, CAJERO)
 *  GET    /api/estudiantes/matricula/{mat}     (ADMIN, CAJERO)
 *  PUT    /api/estudiantes/{id}                (ADMIN)
 *  DELETE /api/estudiantes/{id}                (ADMIN)  -> estado INACTIVO
 */
@RestController
@RequestMapping("/api/estudiantes")
public class EstudianteController {

    private final EstudianteRepositorio repo;

    public EstudianteController(EstudianteRepositorio repo) {
        this.repo = repo;
    }

    public record EstudianteUpdate(@NotBlank String nombre, @NotBlank String apellido, @NotBlank @Email String correo,
                                   String telefono, @NotNull Integer carreraId, @NotNull Integer recintoId,
                                   @NotBlank @Pattern(regexp = "ACTIVO|INACTIVO|GRADUADO") String estado) {
    }

    @GetMapping
    public List<Map<String, Object>> listar() {
        return repo.listar();
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtener(@PathVariable int id) {
        return repo.porId(id);
    }

    @GetMapping("/matricula/{matricula}")
    public Map<String, Object> porMatricula(@PathVariable String matricula) {
        return repo.porMatricula(matricula);
    }

    @PutMapping("/{id}")
    public Map<String, Object> actualizar(@PathVariable int id, @Valid @RequestBody EstudianteUpdate r) {
        return repo.actualizar(id, r.nombre(), r.apellido(), r.correo(), r.telefono(), r.carreraId(), r.recintoId(), r.estado());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable int id) {
        repo.eliminar(id);
    }
}
