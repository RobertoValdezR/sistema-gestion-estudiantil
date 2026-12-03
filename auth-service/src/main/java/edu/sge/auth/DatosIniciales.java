package edu.sge.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Al arrancar, crea los usuarios de prueba (admin, caja, estudiante) si no existen.
 * Se hace desde Java porque la clave debe guardarse cifrada con BCrypt.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final UsuarioRepositorio repo;
    private final AuthPropiedades props;

    public DatosIniciales(UsuarioRepositorio repo, AuthPropiedades props) {
        this.repo = repo;
        this.props = props;
    }

    @Override
    public void run(String... args) {
        if (props.usuariosDemo() == null) return;
        var bcrypt = new BCryptPasswordEncoder();
        for (var u : props.usuariosDemo()) {
            if (repo.buscarPorNombre(u.usuario()).isEmpty()) {
                repo.insertar(u.usuario(), bcrypt.encode(u.clave()), u.nombre(), null, u.rol(), u.estudianteId());
                log.info("Usuario de prueba creado: {} ({})", u.usuario(), u.rol());
            }
        }
    }
}
