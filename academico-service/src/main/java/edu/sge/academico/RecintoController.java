package edu.sge.academico;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * RECINTOS y AULAS con GEOLOCALIZACIÓN.
 *
 *  GET  /api/academico/recintos                       (público) lista para el mapa
 *  GET  /api/academico/recintos/cercanos?lat=&lng=    (público) ordenados por distancia (km)
 *  CRUD /api/academico/recintos/{id}                   (ADMIN)
 *  CRUD /api/academico/aulas                           (ADMIN; lectura para todos)
 */
@RestController
@RequestMapping("/api/academico")
public class RecintoController {

    private final AcademicoRepositorio repo;

    public RecintoController(AcademicoRepositorio repo) {
        this.repo = repo;
    }

    public record RecintoRequest(@NotBlank String nombre, @NotBlank String ciudad, String direccion,
                                 @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitud,
                                 @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitud,
                                 Boolean activo) {
    }

    public record AulaRequest(@NotNull Integer recintoId, @NotBlank String codigo, String edificio, @NotNull @Positive Integer capacidad,
                              @NotNull BigDecimal latitud, @NotNull BigDecimal longitud, Boolean activo) {
    }

    // ---------- Recintos ----------
    @GetMapping("/recintos")
    public List<Map<String, Object>> recintos() {
        return repo.recintos();
    }

    /** Geolocalización: recibe la ubicación del usuario (GPS del navegador) y ordena los recintos por cercanía. */
    @GetMapping("/recintos/cercanos")
    public List<Map<String, Object>> cercanos(@RequestParam BigDecimal lat, @RequestParam BigDecimal lng) {
        return repo.recintosCercanos(lat, lng);
    }

    @GetMapping("/recintos/{id}")
    public Map<String, Object> recinto(@PathVariable int id) {
        return repo.recinto(id);
    }

    @PostMapping("/recintos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearRecinto(@Valid @RequestBody RecintoRequest r) {
        return repo.insertarRecinto(r.nombre(), r.ciudad(), r.direccion(), r.latitud(), r.longitud());
    }

    @PutMapping("/recintos/{id}")
    public Map<String, Object> actualizarRecinto(@PathVariable int id, @Valid @RequestBody RecintoRequest r) {
        return repo.actualizarRecinto(id, r.nombre(), r.ciudad(), r.direccion(), r.latitud(), r.longitud(), r.activo() == null || r.activo());
    }

    @DeleteMapping("/recintos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarRecinto(@PathVariable int id) {
        repo.eliminarRecinto(id);
    }

    // ---------- Aulas ----------
    @GetMapping("/aulas")
    public List<Map<String, Object>> aulas(@RequestParam(required = false) Integer recintoId) {
        return repo.aulas(recintoId);
    }

    @GetMapping("/aulas/{id}")
    public Map<String, Object> aula(@PathVariable int id) {
        return repo.aula(id);
    }

    @PostMapping("/aulas")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearAula(@Valid @RequestBody AulaRequest r) {
        return repo.insertarAula(r.recintoId(), r.codigo(), r.edificio(), r.capacidad(), r.latitud(), r.longitud());
    }

    @PutMapping("/aulas/{id}")
    public Map<String, Object> actualizarAula(@PathVariable int id, @Valid @RequestBody AulaRequest r) {
        return repo.actualizarAula(id, r.recintoId(), r.codigo(), r.edificio(), r.capacidad(), r.latitud(), r.longitud(), r.activo() == null || r.activo());
    }

    @DeleteMapping("/aulas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarAula(@PathVariable int id) {
        repo.eliminarAula(id);
    }
}
