package edu.sge.comun;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Date;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Ejecuta STORED PROCEDURES de SQL Server.
 *
 * Todos los repositorios del sistema usan esta clase, así ningún
 * microservicio escribe SQL directo: solo llama "EXEC esquema.sp_Nombre ?, ?".
 *
 * Cada fila que devuelve el SP se convierte en un Map con las columnas en
 * camelCase (ej. "NombreCompleto" -> "nombreCompleto") para que el JSON se vea bien.
 */
@Component
public class SpEjecutor {

    private final JdbcTemplate jdbc;

    public SpEjecutor(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Ejecuta un SP y devuelve todas las filas. */
    public List<Map<String, Object>> lista(String sp, Object... parametros) {
        return jdbc.query(sql(sp, parametros.length),
                        ps -> asignar(ps, parametros),
                        (rs, i) -> {
                            var meta = rs.getMetaData();
                            Map<String, Object> fila = new LinkedHashMap<>();
                            for (int c = 1; c <= meta.getColumnCount(); c++) {
                                fila.put(camelCase(meta.getColumnLabel(c)), convertir(rs.getObject(c)));
                            }
                            return fila;
                        });
    }

    /** Ejecuta un SP y devuelve la primera fila; si no hay, lanza 404. */
    public Map<String, Object> uno(String sp, Object... parametros) {
        return lista(sp, parametros).stream().findFirst()
                .orElseThrow(() -> new NoEncontradoException("Registro no encontrado"));
    }

    /** Ejecuta un SP que no devuelve filas (ej. eliminar). */
    public void ejecutar(String sp, Object... parametros) {
        jdbc.update(sql(sp, parametros.length), ps -> asignar(ps, parametros));
    }

    // ---------------------------------------------------------------- helpers

    /** Arma "EXEC esquema.sp ?, ?, ?" (el nombre del SP es una constante del código, nunca del usuario). */
    private static String sql(String sp, int cantidad) {
        String marcas = String.join(", ", java.util.Collections.nCopies(cantidad, "?"));
        return "EXEC " + sp + (cantidad > 0 ? " " + marcas : "");
    }

    /** Asigna los parámetros. Los null se envían como NULL de texto (SQL Server lo convierte a cualquier tipo). */
    private static void asignar(java.sql.PreparedStatement ps, Object[] parametros) throws java.sql.SQLException {
        for (int i = 0; i < parametros.length; i++) {
            if (parametros[i] == null) ps.setNull(i + 1, Types.NVARCHAR);
            else ps.setObject(i + 1, parametros[i]);
        }
    }

    private static Object convertir(Object valor) {
        if (valor instanceof Timestamp t) return t.toLocalDateTime();
        if (valor instanceof Date d) return d.toLocalDate();
        return valor;
    }

    private static String camelCase(String columna) {
        if (columna == null || columna.isEmpty()) return columna;
        return Character.toLowerCase(columna.charAt(0)) + columna.substring(1);
    }

    /** Útil para depurar: muestra las columnas de una fila. */
    public static String columnas(Map<String, Object> fila) {
        return fila.keySet().stream().collect(Collectors.joining(", "));
    }
}
