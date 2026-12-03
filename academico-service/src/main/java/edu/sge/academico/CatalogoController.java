package edu.sge.academico;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Catálogos académicos: CARRERAS, MAESTROS, MATERIAS y PERIODOS.
 * Lectura: cualquier usuario logueado (carreras es pública). Escritura: ADMIN.
 */
@RestController
@RequestMapping("/api/academico")
public class CatalogoController {

    private final AcademicoRepositorio repo;

    public CatalogoController(AcademicoRepositorio repo) {
        this.repo = repo;
    }

    public record CarreraRequest(@NotBlank String codigo, @NotBlank String nombre, @NotNull @Positive Integer totalCreditos, Boolean activo) {
    }

    public record MaestroRequest(@NotBlank String nombre, @NotBlank String apellido, @NotBlank @Email String correo,
                                 String especialidad, Boolean activo) {
    }

    public record MateriaRequest(@NotBlank String codigo, @NotBlank String nombre, @NotNull @Min(1) @Max(6) Integer creditos,
                                 @NotNull Integer carreraId, Boolean activo) {
    }

    public record PeriodoRequest(@NotBlank String nombre, @NotNull LocalDate fechaInicio, @NotNull LocalDate fechaFin) {
    }

    private static boolean activo(Boolean b) {
        return b == null || b;
    }

    // ---------- Carreras ----------
    @GetMapping("/carreras")
    public List<Map<String, Object>> carreras() { return repo.carreras(); }

    @GetMapping("/carreras/{id}")
    public Map<String, Object> carrera(@PathVariable int id) { return repo.carrera(id); }

    @PostMapping("/carreras")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearCarrera(@Valid @RequestBody CarreraRequest r) {
        return repo.insertarCarrera(r.codigo(), r.nombre(), r.totalCreditos());
    }

    @PutMapping("/carreras/{id}")
    public Map<String, Object> actualizarCarrera(@PathVariable int id, @Valid @RequestBody CarreraRequest r) {
        return repo.actualizarCarrera(id, r.codigo(), r.nombre(), r.totalCreditos(), activo(r.activo()));
    }

    @DeleteMapping("/carreras/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarCarrera(@PathVariable int id) { repo.eliminarCarrera(id); }

    // ---------- Maestros ----------
    @GetMapping("/maestros")
    public List<Map<String, Object>> maestros() { return repo.maestros(); }

    @GetMapping("/maestros/{id}")
    public Map<String, Object> maestro(@PathVariable int id) { return repo.maestro(id); }

    @PostMapping("/maestros")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearMaestro(@Valid @RequestBody MaestroRequest r) {
        return repo.insertarMaestro(r.nombre(), r.apellido(), r.correo(), r.especialidad());
    }

    @PutMapping("/maestros/{id}")
    public Map<String, Object> actualizarMaestro(@PathVariable int id, @Valid @RequestBody MaestroRequest r) {
        return repo.actualizarMaestro(id, r.nombre(), r.apellido(), r.correo(), r.especialidad(), activo(r.activo()));
    }

    @DeleteMapping("/maestros/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarMaestro(@PathVariable int id) { repo.eliminarMaestro(id); }

    // ---------- Materias ----------
    @GetMapping("/materias")
    public List<Map<String, Object>> materias(@RequestParam(required = false) Integer carreraId) { return repo.materias(carreraId); }

    @GetMapping("/materias/{id}")
    public Map<String, Object> materia(@PathVariable int id) { return repo.materia(id); }

    @PostMapping("/materias")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearMateria(@Valid @RequestBody MateriaRequest r) {
        return repo.insertarMateria(r.codigo(), r.nombre(), r.creditos(), r.carreraId());
    }

    @PutMapping("/materias/{id}")
    public Map<String, Object> actualizarMateria(@PathVariable int id, @Valid @RequestBody MateriaRequest r) {
        return repo.actualizarMateria(id, r.codigo(), r.nombre(), r.creditos(), r.carreraId(), activo(r.activo()));
    }

    @DeleteMapping("/materias/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarMateria(@PathVariable int id) { repo.eliminarMateria(id); }

    // ---------- Periodos ----------
    @GetMapping("/periodos")
    public List<Map<String, Object>> periodos() { return repo.periodos(); }

    @GetMapping("/periodos/activo")
    public Map<String, Object> periodoActivo() {
        return repo.periodoActivo().stream().findFirst().orElse(Map.of());
    }

    @PostMapping("/periodos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearPeriodo(@Valid @RequestBody PeriodoRequest r) {
        return repo.insertarPeriodo(r.nombre(), r.fechaInicio(), r.fechaFin());
    }

    @PutMapping("/periodos/{id}")
    public Map<String, Object> actualizarPeriodo(@PathVariable int id, @Valid @RequestBody PeriodoRequest r) {
        return repo.actualizarPeriodo(id, r.nombre(), r.fechaInicio(), r.fechaFin());
    }

    @PutMapping("/periodos/{id}/activar")
    public Map<String, Object> activarPeriodo(@PathVariable int id) { return repo.activarPeriodo(id); }

    @DeleteMapping("/periodos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarPeriodo(@PathVariable int id) { repo.eliminarPeriodo(id); }
}
