package edu.sge.comun;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Convierte cualquier error en una respuesta JSON clara:  { "estado": 400, "mensaje": "..." }
 *
 *  - THROW 50001 de un stored procedure  -> 400 con el mensaje del SP
 *  - Clave duplicada (UNIQUE)            -> 409
 *  - Validación de datos (@NotBlank...)  -> 400
 *  - Error de otro microservicio (Feign) -> el mismo código y mensaje
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);
    private final ObjectMapper json = new ObjectMapper();

    @ExceptionHandler(NoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> noEncontrado(NoEncontradoException e) {
        return respuesta(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<Map<String, Object>> reglaNegocio(ReglaNegocioException e) {
        return respuesta(e.getEstado(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException e) {
        String mensaje = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return respuesta(HttpStatus.BAD_REQUEST, mensaje);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, Object>> baseDatos(DataAccessException e) {
        Throwable causa = e.getMostSpecificCause();
        if (causa instanceof SQLException sql) {
            if (sql.getErrorCode() >= 50000) {                       // THROW del stored procedure
                return respuesta(HttpStatus.BAD_REQUEST, sql.getMessage());
            }
            if (sql.getErrorCode() == 2627 || sql.getErrorCode() == 2601) {   // UNIQUE
                return respuesta(HttpStatus.CONFLICT, "Ya existe un registro con esos datos (valor duplicado).");
            }
            if (sql.getErrorCode() == 547) {                         // FK o CHECK
                return respuesta(HttpStatus.BAD_REQUEST, "Los datos no cumplen las reglas de la base de datos: " + sql.getMessage());
            }
        }
        log.error("Error de base de datos", e);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Error de base de datos: " + causa.getMessage());
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> otroServicio(FeignException e) {
        HttpStatus estado = HttpStatus.resolve(e.status());
        if (estado == null) {
            return respuesta(HttpStatus.SERVICE_UNAVAILABLE, "Un microservicio necesario no está disponible. Intente en unos segundos.");
        }
        String mensaje = e.getMessage();
        try {
            JsonNode cuerpo = json.readTree(e.contentUTF8());
            if (cuerpo.hasNonNull("mensaje")) mensaje = cuerpo.get("mensaje").asText();
        } catch (Exception ignorar) {
            // el cuerpo no era JSON: se deja el mensaje original
        }
        return respuesta(estado, mensaje);
    }

    private static ResponseEntity<Map<String, Object>> respuesta(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("estado", estado.value(), "mensaje", mensaje == null ? "" : mensaje));
    }
}
