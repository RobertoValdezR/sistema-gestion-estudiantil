package edu.sge.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Filtro de SEGURIDAD que se ejecuta en cada petición a /api/**
 *
 *  1. Rutas públicas (login, solicitud de inscripción, carreras y recintos): pasan sin token.
 *  2. Las demás exigen "Authorization: Bearer <token JWT>".
 *  3. Se revisa el ROL: ADMIN, CAJERO o ESTUDIANTE.
 *  4. Un ESTUDIANTE solo puede consultar SUS datos (/estudiante/{suId}).
 *  5. Se reenvían X-Usuario, X-Rol y X-Estudiante-Id al microservicio.
 */
@Component
public class FiltroSeguridad implements GlobalFilter, Ordered {

    private static final Pattern RUTA_ESTUDIANTE =
            Pattern.compile("^/api/(?:.+/estudiante|estudiantes|facturacion/estado)/(\\d+)(?:/.*)?$");

    private final SecretKey clave;

    public FiltroSeguridad(@Value("${sge.jwt.secreto}") String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest req = exchange.getRequest();
        String ruta = req.getPath().value();
        HttpMethod metodo = req.getMethod();

        if (!ruta.startsWith("/api/")) {
            return chain.filter(exchange);                    // páginas web y archivos estáticos
        }

        // Nadie puede inventarse estos encabezados desde el navegador
        ServerHttpRequest.Builder limpio = req.mutate().headers(h -> {
            h.remove("X-Usuario");
            h.remove("X-Rol");
            h.remove("X-Estudiante-Id");
        });

        if (esPublica(metodo, ruta)) {
            return chain.filter(exchange.mutate().request(limpio.build()).build());
        }

        String auth = req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth == null || !auth.startsWith("Bearer ")) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Debe iniciar sesión.");
        }

        Claims datos;
        try {
            datos = Jwts.parser().verifyWith(clave).build().parseSignedClaims(auth.substring(7)).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Sesión inválida o expirada. Inicie sesión de nuevo.");
        }

        String usuario = datos.getSubject();
        String rol = datos.get("rol", String.class);
        Integer estudianteId = datos.get("estudianteId", Integer.class);

        String negado = verificarPermiso(metodo, ruta, rol, estudianteId);
        if (negado != null) {
            return error(exchange, HttpStatus.FORBIDDEN, negado);
        }

        ServerHttpRequest conSesion = limpio.headers(h -> {
            h.set("X-Usuario", usuario);
            h.set("X-Rol", rol);
            if (estudianteId != null) h.set("X-Estudiante-Id", String.valueOf(estudianteId));
        }).build();
        return chain.filter(exchange.mutate().request(conSesion).build());
    }

    private static boolean esPublica(HttpMethod metodo, String ruta) {
        if (HttpMethod.POST.equals(metodo)) {
            return ruta.equals("/api/auth/login") || ruta.equals("/api/inscripciones");
        }
        if (HttpMethod.GET.equals(metodo)) {
            return ruta.startsWith("/api/academico/carreras") || ruta.startsWith("/api/academico/recintos");
        }
        return false;
    }

    /** Devuelve null si tiene permiso, o el mensaje de por qué no. */
    private static String verificarPermiso(HttpMethod metodo, String ruta, String rol, Integer estudianteId) {
        boolean lectura = HttpMethod.GET.equals(metodo);
        boolean admin = "ADMIN".equals(rol);
        boolean cajero = "CAJERO".equals(rol);

        if (admin) return null;                                   // el administrador puede todo

        // ---- Solo ADMIN ----
        if (ruta.startsWith("/api/auth/usuarios") || ruta.startsWith("/api/inscripciones")
                || (ruta.startsWith("/api/academico/") && !lectura && !ruta.startsWith("/api/academico/selecciones"))
                || (ruta.startsWith("/api/notas") && !lectura)
                || ruta.startsWith("/api/notas/seccion")
                || (ruta.startsWith("/api/academico/secciones/") && ruta.endsWith("/estudiantes"))
                || (ruta.startsWith("/api/anuncios") && !lectura)
                || (ruta.startsWith("/api/ia/conocimiento") && !lectura)
                || (ruta.startsWith("/api/facturacion/conceptos") && !lectura)
                || (ruta.startsWith("/api/estudiantes") && !lectura)) {
            return "Solo el administrador puede realizar esta acción.";
        }

        // ---- ADMIN o CAJERO ----
        boolean soloCaja = ruta.startsWith("/api/facturacion/pagos")
                || (ruta.startsWith("/api/facturacion/facturas") && !lectura)
                || (ruta.equals("/api/facturacion/facturas") && lectura)
                || ruta.equals("/api/estudiantes")
                || ruta.startsWith("/api/estudiantes/matricula");
        if (soloCaja) {
            return cajero ? null : "Solo caja o administración pueden realizar esta acción.";
        }

        // ---- ESTUDIANTE: solo sus propios datos ----
        if ("ESTUDIANTE".equals(rol)) {
            Matcher m = RUTA_ESTUDIANTE.matcher(ruta);
            if (m.matches() && (estudianteId == null || !m.group(1).equals(String.valueOf(estudianteId)))) {
                return "No puede consultar datos de otro estudiante.";
            }
        }
        return null;
    }

    private static Mono<Void> error(ServerWebExchange exchange, HttpStatus estado, String mensaje) {
        var resp = exchange.getResponse();
        resp.setStatusCode(estado);
        resp.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String cuerpo = "{\"estado\":" + estado.value() + ",\"mensaje\":\"" + mensaje.replace("\"", "'") + "\"}";
        DataBuffer buffer = resp.bufferFactory().wrap(cuerpo.getBytes(StandardCharsets.UTF_8));
        return resp.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -1;   // antes que el enrutamiento
    }
}
