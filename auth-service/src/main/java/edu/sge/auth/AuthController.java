package edu.sge.auth;

import edu.sge.comun.ReglaNegocioException;
import edu.sge.comun.Sesion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Endpoints de autenticación y administración de usuarios.
 *
 *  POST   /api/auth/login              (público)  usuario + clave  ->  token JWT
 *  PUT    /api/auth/clave              (logueado) cambiar mi clave
 *  GET    /api/auth/usuarios           (ADMIN)
 *  POST   /api/auth/usuarios           (ADMIN / otros microservicios)
 *  PUT    /api/auth/usuarios/{id}      (ADMIN)
 *  DELETE /api/auth/usuarios/{id}      (ADMIN)
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioRepositorio repo;
    private final JwtServicio jwt;
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    public AuthController(UsuarioRepositorio repo, JwtServicio jwt) {
        this.repo = repo;
        this.jwt = jwt;
    }

    public record LoginRequest(@NotBlank String usuario, @NotBlank String clave) {
    }

    public record UsuarioRequest(@NotBlank String usuario, @NotBlank @Size(min = 6) String clave,
                                 @NotBlank String nombreCompleto, String correo,
                                 @NotBlank @Pattern(regexp = "ADMIN|CAJERO|ESTUDIANTE") String rol,
                                 Integer estudianteId) {
    }

    public record UsuarioUpdate(@NotBlank String nombreCompleto, String correo,
                                @NotBlank @Pattern(regexp = "ADMIN|CAJERO|ESTUDIANTE") String rol, boolean activo) {
    }

    public record CambioClave(@NotBlank String claveActual, @NotBlank @Size(min = 6) String claveNueva) {
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest req) {
        Map<String, Object> u = repo.buscarPorNombre(req.usuario().trim())
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.UNAUTHORIZED, "Usuario o clave incorrectos."));

        if (!Boolean.TRUE.equals(u.get("activo"))) {
            throw new ReglaNegocioException(HttpStatus.UNAUTHORIZED, "El usuario está desactivado.");
        }
        if (!bcrypt.matches(req.clave(), (String) u.get("claveHash"))) {
            throw new ReglaNegocioException(HttpStatus.UNAUTHORIZED, "Usuario o clave incorrectos.");
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("token", jwt.generar(u));
        resp.put("usuario", u.get("nombreUsuario"));
        resp.put("nombre", u.get("nombreCompleto"));
        resp.put("rol", u.get("rol"));
        resp.put("estudianteId", u.get("estudianteId"));
        return resp;
    }

    @PutMapping("/clave")
    public Map<String, Object> cambiarClave(@RequestHeader(Sesion.USUARIO) String usuario, @Valid @RequestBody CambioClave req) {
        Map<String, Object> u = repo.buscarPorNombre(usuario).orElseThrow();
        if (!bcrypt.matches(req.claveActual(), (String) u.get("claveHash"))) {
            throw new ReglaNegocioException("La clave actual no es correcta.");
        }
        repo.cambiarClave(usuario, bcrypt.encode(req.claveNueva()));
        return Map.of("mensaje", "Clave actualizada.");
    }

    @GetMapping("/usuarios")
    public List<Map<String, Object>> listar() {
        return repo.listar();
    }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@Valid @RequestBody UsuarioRequest req) {
        return repo.insertar(req.usuario(), bcrypt.encode(req.clave()), req.nombreCompleto(), req.correo(), req.rol(), req.estudianteId());
    }

    @PutMapping("/usuarios/{id}")
    public Map<String, Object> actualizar(@PathVariable int id, @Valid @RequestBody UsuarioUpdate req) {
        return repo.actualizar(id, req.nombreCompleto(), req.correo(), req.rol(), req.activo());
    }

    @DeleteMapping("/usuarios/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable int id) {
        repo.eliminar(id);
    }
}
