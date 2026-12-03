package edu.sge.estudiantes;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 *  POST /api/inscripciones                (público)  el aspirante envía su solicitud
 *  GET  /api/inscripciones?estado=...     (ADMIN)
 *  GET  /api/inscripciones/{id}           (ADMIN)
 *  PUT  /api/inscripciones/{id}/aprobar   (ADMIN)
 *  PUT  /api/inscripciones/{id}/rechazar  (ADMIN)
 */
@RestController
@RequestMapping("/api/inscripciones")
public class InscripcionController {

    private final EstudianteRepositorio repo;
    private final InscripcionServicio servicio;

    public InscripcionController(EstudianteRepositorio repo, InscripcionServicio servicio) {
        this.repo = repo;
        this.servicio = servicio;
    }

    public record SolicitudRequest(
            @NotBlank @Size(max = 80) String nombre,
            @NotBlank @Size(max = 80) String apellido,
            @NotBlank @Pattern(regexp = "\\d{3}-?\\d{7}-?\\d", message = "formato de cédula inválido (000-0000000-0)") String cedula,
            @NotBlank @Email String correo,
            String telefono,
            @Past LocalDate fechaNacimiento,
            @NotNull Integer carreraId,
            @NotNull Integer recintoId) {
    }

    public record Rechazo(@NotBlank String observacion) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> solicitar(@Valid @RequestBody SolicitudRequest r) {
        return repo.insertarSolicitud(r.nombre().trim(), r.apellido().trim(), r.cedula().trim(), r.correo().trim(),
                r.telefono(), r.fechaNacimiento(), r.carreraId(), r.recintoId());
    }

    @GetMapping
    public List<Map<String, Object>> listar(@RequestParam(required = false) String estado) {
        return repo.listarSolicitudes(estado);
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtener(@PathVariable int id) {
        return repo.solicitudPorId(id);
    }

    @PutMapping("/{id}/aprobar")
    public Map<String, Object> aprobar(@PathVariable int id) {
        return servicio.aprobar(id);
    }

    @PutMapping("/{id}/rechazar")
    public Map<String, Object> rechazar(@PathVariable int id, @Valid @RequestBody Rechazo r) {
        return repo.rechazarSolicitud(id, r.observacion());
    }
}
