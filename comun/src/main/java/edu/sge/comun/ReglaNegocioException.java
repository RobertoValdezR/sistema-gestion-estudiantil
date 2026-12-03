package edu.sge.comun;

import org.springframework.http.HttpStatus;

/** Error de regla de negocio (ej. "no tiene la inscripción pagada"). Por defecto HTTP 400. */
public class ReglaNegocioException extends RuntimeException {
    private final HttpStatus estado;

    public ReglaNegocioException(String mensaje) {
        this(HttpStatus.BAD_REQUEST, mensaje);
    }

    public ReglaNegocioException(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() {
        return estado;
    }
}
