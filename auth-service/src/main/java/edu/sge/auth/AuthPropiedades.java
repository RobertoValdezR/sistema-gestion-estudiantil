package edu.sge.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Lee la sección "sge:" del application.yml. */
@ConfigurationProperties(prefix = "sge")
public record AuthPropiedades(Jwt jwt, List<UsuarioDemo> usuariosDemo) {

    public record Jwt(String secreto, int horasValidez) {
    }

    public record UsuarioDemo(String usuario, String clave, String nombre, String rol, Integer estudianteId) {
    }
}
