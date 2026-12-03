package edu.sge.ia;

import edu.sge.comun.Sesion;
import edu.sge.comun.SpEjecutor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 *  POST   /api/ia/chat                 enviar pregunta -> { respuesta, fuente }
 *  GET    /api/ia/historial            mis últimas conversaciones
 *  GET    /api/ia/estado               ¿está conectada la IA?
 *  CRUD   /api/ia/conocimiento         base de conocimiento (ADMIN)
 */
@RestController
@RequestMapping("/api/ia")
public class IaController {

    private final AsistenteServicio asistente;
    private final SpEjecutor sp;

    public IaController(AsistenteServicio asistente, SpEjecutor sp) {
        this.asistente = asistente;
        this.sp = sp;
    }

    public record Pregunta(@NotBlank @Size(max = 1000) String pregunta) {
    }

    public record ConocimientoRequest(@NotBlank String categoria, @NotBlank @Size(max = 300) String pregunta,
                                      @NotBlank @Size(max = 2000) String respuesta, Boolean activo) {
    }

    @PostMapping("/chat")
    public Map<String, Object> chat(@RequestHeader(Sesion.USUARIO) String usuario,
                                    @RequestHeader(Sesion.ROL) String rol,
                                    @RequestHeader(value = Sesion.ESTUDIANTE_ID, required = false) Integer estudianteId,
                                    @Valid @RequestBody Pregunta p) {
        return asistente.responder(usuario, rol, estudianteId, p.pregunta().trim());
    }

    @GetMapping("/historial")
    public List<Map<String, Object>> historial(@RequestHeader(Sesion.USUARIO) String usuario) {
        return sp.lista("ia.sp_Conversacion_PorUsuario", usuario, 20);
    }

    @GetMapping("/estado")
    public Map<String, Object> estado() {
        String p = asistente.proveedor();
        return Map.of("modo", "BASE_CONOCIMIENTO".equals(p) ? "BASE_CONOCIMIENTO" : "IA", "proveedor", p);
    }

    // ---------- Base de conocimiento ----------
    @GetMapping("/conocimiento")
    public List<Map<String, Object>> conocimiento() {
        return sp.lista("ia.sp_Conocimiento_Listar");
    }

    @PostMapping("/conocimiento")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@Valid @RequestBody ConocimientoRequest r) {
        return sp.uno("ia.sp_Conocimiento_Insertar", r.categoria(), r.pregunta(), r.respuesta());
    }

    @PutMapping("/conocimiento/{id}")
    public Map<String, Object> actualizar(@PathVariable int id, @Valid @RequestBody ConocimientoRequest r) {
        return sp.uno("ia.sp_Conocimiento_Actualizar", id, r.categoria(), r.pregunta(), r.respuesta(), r.activo() == null || r.activo());
    }

    @DeleteMapping("/conocimiento/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable int id) {
        sp.ejecutar("ia.sp_Conocimiento_Eliminar", id);
    }
}
