package edu.sge.auth;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;

/**
 * Genera el TOKEN JWT que recibe el usuario al iniciar sesión.
 * El token lleva dentro (firmado) el usuario, su rol y su id de estudiante.
 * El API Gateway lo valida con la misma clave secreta.
 */
@Service
public class JwtServicio {

    private final SecretKey clave;
    private final int horas;

    public JwtServicio(AuthPropiedades props) {
        this.clave = Keys.hmacShaKeyFor(props.jwt().secreto().getBytes(StandardCharsets.UTF_8));
        this.horas = props.jwt().horasValidez();
    }

    public String generar(Map<String, Object> usuario) {
        Instant ahora = Instant.now();
        var builder = Jwts.builder()
                .subject((String) usuario.get("nombreUsuario"))
                .claim("rol", usuario.get("rol"))
                .claim("nombre", usuario.get("nombreCompleto"))
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(horas, ChronoUnit.HOURS)));
        if (usuario.get("estudianteId") != null) {
            builder.claim("estudianteId", usuario.get("estudianteId"));
        }
        return builder.signWith(clave).compact();
    }
}
