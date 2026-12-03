package edu.sge.anuncios;

import edu.sge.comun.SpEjecutor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * ANUNCIOS y EVENTOS DEL CALENDARIO. Lectura: todos los usuarios. Escritura: ADMIN.
 *
 *  GET  /api/anuncios              todos           GET /api/anuncios/vigentes   activos y no vencidos
 *  CRUD /api/anuncios/{id}
 *  GET  /api/anuncios/eventos      calendario      GET /api/anuncios/eventos/proximos
 *  CRUD /api/anuncios/eventos/{id}
 */
@RestController
@RequestMapping("/api/anuncios")
public class AnunciosController {

    private final SpEjecutor sp;

    public AnunciosController(SpEjecutor sp) {
        this.sp = sp;
    }

    public record AnuncioRequest(@NotBlank @Size(max = 150) String titulo, @NotBlank @Size(max = 2000) String contenido,
                                 @NotBlank String categoria, LocalDate fechaExpira, Boolean activo) {
    }

    public record EventoRequest(@NotBlank String titulo, String descripcion, @NotNull LocalDate fechaInicio,
                                @NotNull LocalDate fechaFin, @NotBlank String tipo) {
    }

    // ---------- Anuncios ----------
    @GetMapping
    public List<Map<String, Object>> listar() { return sp.lista("anuncios.sp_Anuncio_Listar"); }

    @GetMapping("/vigentes")
    public List<Map<String, Object>> vigentes() { return sp.lista("anuncios.sp_Anuncio_Vigentes"); }

    @GetMapping("/{id:\\d+}")
    public Map<String, Object> obtener(@PathVariable int id) { return sp.uno("anuncios.sp_Anuncio_ObtenerPorId", id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@Valid @RequestBody AnuncioRequest r) {
        return sp.uno("anuncios.sp_Anuncio_Insertar", r.titulo(), r.contenido(), r.categoria(), r.fechaExpira());
    }

    @PutMapping("/{id:\\d+}")
    public Map<String, Object> actualizar(@PathVariable int id, @Valid @RequestBody AnuncioRequest r) {
        return sp.uno("anuncios.sp_Anuncio_Actualizar", id, r.titulo(), r.contenido(), r.categoria(), r.fechaExpira(),
                r.activo() == null || r.activo());
    }

    @DeleteMapping("/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable int id) { sp.ejecutar("anuncios.sp_Anuncio_Eliminar", id); }

    // ---------- Calendario ----------
    @GetMapping("/eventos")
    public List<Map<String, Object>> eventos() { return sp.lista("anuncios.sp_Evento_Listar"); }

    @GetMapping("/eventos/proximos")
    public List<Map<String, Object>> proximos() { return sp.lista("anuncios.sp_Evento_Proximos"); }

    @PostMapping("/eventos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearEvento(@Valid @RequestBody EventoRequest r) {
        return sp.uno("anuncios.sp_Evento_Insertar", r.titulo(), r.descripcion(), r.fechaInicio(), r.fechaFin(), r.tipo());
    }

    @PutMapping("/eventos/{id}")
    public Map<String, Object> actualizarEvento(@PathVariable int id, @Valid @RequestBody EventoRequest r) {
        return sp.uno("anuncios.sp_Evento_Actualizar", id, r.titulo(), r.descripcion(), r.fechaInicio(), r.fechaFin(), r.tipo());
    }

    @DeleteMapping("/eventos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarEvento(@PathVariable int id) { sp.ejecutar("anuncios.sp_Evento_Eliminar", id); }
}
