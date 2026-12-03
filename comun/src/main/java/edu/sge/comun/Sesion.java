package edu.sge.comun;

import org.springframework.http.HttpStatus;

/**
 * Datos del usuario que hace la petición.
 *
 * El API Gateway valida el token JWT y reenvía estos encabezados a los
 * microservicios. Los servicios confían en ellos porque solo el Gateway
 * está expuesto al navegador.
 */
public final class Sesion {
    public static final String USUARIO = "X-Usuario";
    public static final String ROL = "X-Rol";
    public static final String ESTUDIANTE_ID = "X-Estudiante-Id";

    public static final String ADMIN = "ADMIN";
    public static final String CAJERO = "CAJERO";
    public static final String ESTUDIANTE = "ESTUDIANTE";

    private Sesion() {
    }

    public static boolean esEstudiante(String rol) {
        return ESTUDIANTE.equals(rol);
    }

    /** Si quien llama es un estudiante, solo puede ver sus propios datos. */
    public static void verificarPropietario(String rol, Integer estudianteSesion, Object estudianteRecurso) {
        if (esEstudiante(rol)) {
            String recurso = String.valueOf(estudianteRecurso);
            if (estudianteSesion == null || !recurso.equals(String.valueOf(estudianteSesion))) {
                throw new ReglaNegocioException(HttpStatus.FORBIDDEN, "No tienes permiso para ver datos de otro estudiante.");
            }
        }
    }
}
