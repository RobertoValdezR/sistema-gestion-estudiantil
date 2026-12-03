package edu.sge.academico;

import edu.sge.comun.SpEjecutor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Acceso a datos del esquema "academico": cada método = un stored procedure. */
@Repository
public class AcademicoRepositorio {

    private final SpEjecutor sp;

    public AcademicoRepositorio(SpEjecutor sp) {
        this.sp = sp;
    }

    // ---------------- Recinto ----------------
    public List<Map<String, Object>> recintos() { return sp.lista("academico.sp_Recinto_Listar"); }
    public Map<String, Object> recinto(int id) { return sp.uno("academico.sp_Recinto_ObtenerPorId", id); }
    public Map<String, Object> insertarRecinto(String nombre, String ciudad, String direccion, BigDecimal lat, BigDecimal lng) {
        return sp.uno("academico.sp_Recinto_Insertar", nombre, ciudad, direccion, lat, lng);
    }
    public Map<String, Object> actualizarRecinto(int id, String nombre, String ciudad, String direccion, BigDecimal lat, BigDecimal lng, boolean activo) {
        return sp.uno("academico.sp_Recinto_Actualizar", id, nombre, ciudad, direccion, lat, lng, activo);
    }
    public void eliminarRecinto(int id) { sp.ejecutar("academico.sp_Recinto_Eliminar", id); }
    public List<Map<String, Object>> recintosCercanos(BigDecimal lat, BigDecimal lng) {
        return sp.lista("academico.sp_Recinto_Cercanos", lat, lng);
    }

    // ---------------- Aula ----------------
    public List<Map<String, Object>> aulas(Integer recintoId) { return sp.lista("academico.sp_Aula_Listar", recintoId); }
    public Map<String, Object> aula(int id) { return sp.uno("academico.sp_Aula_ObtenerPorId", id); }
    public Map<String, Object> insertarAula(int recintoId, String codigo, String edificio, int capacidad, BigDecimal lat, BigDecimal lng) {
        return sp.uno("academico.sp_Aula_Insertar", recintoId, codigo, edificio, capacidad, lat, lng);
    }
    public Map<String, Object> actualizarAula(int id, int recintoId, String codigo, String edificio, int capacidad, BigDecimal lat, BigDecimal lng, boolean activo) {
        return sp.uno("academico.sp_Aula_Actualizar", id, recintoId, codigo, edificio, capacidad, lat, lng, activo);
    }
    public void eliminarAula(int id) { sp.ejecutar("academico.sp_Aula_Eliminar", id); }

    // ---------------- Carrera ----------------
    public List<Map<String, Object>> carreras() { return sp.lista("academico.sp_Carrera_Listar"); }
    public Map<String, Object> carrera(int id) { return sp.uno("academico.sp_Carrera_ObtenerPorId", id); }
    public Map<String, Object> insertarCarrera(String codigo, String nombre, int totalCreditos) {
        return sp.uno("academico.sp_Carrera_Insertar", codigo, nombre, totalCreditos);
    }
    public Map<String, Object> actualizarCarrera(int id, String codigo, String nombre, int totalCreditos, boolean activo) {
        return sp.uno("academico.sp_Carrera_Actualizar", id, codigo, nombre, totalCreditos, activo);
    }
    public void eliminarCarrera(int id) { sp.ejecutar("academico.sp_Carrera_Eliminar", id); }

    // ---------------- Maestro ----------------
    public List<Map<String, Object>> maestros() { return sp.lista("academico.sp_Maestro_Listar"); }
    public Map<String, Object> maestro(int id) { return sp.uno("academico.sp_Maestro_ObtenerPorId", id); }
    public Map<String, Object> insertarMaestro(String nombre, String apellido, String correo, String especialidad) {
        return sp.uno("academico.sp_Maestro_Insertar", nombre, apellido, correo, especialidad);
    }
    public Map<String, Object> actualizarMaestro(int id, String nombre, String apellido, String correo, String especialidad, boolean activo) {
        return sp.uno("academico.sp_Maestro_Actualizar", id, nombre, apellido, correo, especialidad, activo);
    }
    public void eliminarMaestro(int id) { sp.ejecutar("academico.sp_Maestro_Eliminar", id); }

    // ---------------- Materia ----------------
    public List<Map<String, Object>> materias(Integer carreraId) { return sp.lista("academico.sp_Materia_Listar", carreraId); }
    public Map<String, Object> materia(int id) { return sp.uno("academico.sp_Materia_ObtenerPorId", id); }
    public Map<String, Object> insertarMateria(String codigo, String nombre, int creditos, int carreraId) {
        return sp.uno("academico.sp_Materia_Insertar", codigo, nombre, creditos, carreraId);
    }
    public Map<String, Object> actualizarMateria(int id, String codigo, String nombre, int creditos, int carreraId, boolean activo) {
        return sp.uno("academico.sp_Materia_Actualizar", id, codigo, nombre, creditos, carreraId, activo);
    }
    public void eliminarMateria(int id) { sp.ejecutar("academico.sp_Materia_Eliminar", id); }

    // ---------------- Periodo ----------------
    public List<Map<String, Object>> periodos() { return sp.lista("academico.sp_Periodo_Listar"); }
    public List<Map<String, Object>> periodoActivo() { return sp.lista("academico.sp_Periodo_ObtenerActivo"); }
    public Map<String, Object> insertarPeriodo(String nombre, LocalDate inicio, LocalDate fin) {
        return sp.uno("academico.sp_Periodo_Insertar", nombre, inicio, fin);
    }
    public Map<String, Object> actualizarPeriodo(int id, String nombre, LocalDate inicio, LocalDate fin) {
        return sp.uno("academico.sp_Periodo_Actualizar", id, nombre, inicio, fin);
    }
    public Map<String, Object> activarPeriodo(int id) { return sp.uno("academico.sp_Periodo_Activar", id); }
    public void eliminarPeriodo(int id) { sp.ejecutar("academico.sp_Periodo_Eliminar", id); }

    // ---------------- Sección ----------------
    public List<Map<String, Object>> secciones(Integer periodoId) { return sp.lista("academico.sp_Seccion_Listar", periodoId); }
    public Map<String, Object> seccion(int id) { return sp.uno("academico.sp_Seccion_ObtenerPorId", id); }
    public Map<String, Object> insertarSeccion(int materiaId, int periodoId, int maestroId, int aulaId, String numero, String horario, int cupo) {
        return sp.uno("academico.sp_Seccion_Insertar", materiaId, periodoId, maestroId, aulaId, numero, horario, cupo);
    }
    public Map<String, Object> actualizarSeccion(int id, int materiaId, int periodoId, int maestroId, int aulaId, String numero, String horario, int cupo, boolean activo) {
        return sp.uno("academico.sp_Seccion_Actualizar", id, materiaId, periodoId, maestroId, aulaId, numero, horario, cupo, activo);
    }
    public void eliminarSeccion(int id) { sp.ejecutar("academico.sp_Seccion_Eliminar", id); }
    public List<Map<String, Object>> estudiantesDeSeccion(int seccionId) { return sp.lista("academico.sp_Seleccion_PorSeccion", seccionId); }

    // ---------------- Selección de materias ----------------
    public Map<String, Object> inscribir(int estudianteId, int seccionId) { return sp.uno("academico.sp_Seleccion_Inscribir", estudianteId, seccionId); }
    public List<Map<String, Object>> seleccionesDe(int estudianteId, Integer periodoId) {
        return sp.lista("academico.sp_Seleccion_PorEstudiante", estudianteId, periodoId);
    }
    public Map<String, Object> seleccion(int id) { return sp.uno("academico.sp_Seleccion_ObtenerPorId", id); }
    public Map<String, Object> retirar(int id) { return sp.uno("academico.sp_Seleccion_Retirar", id); }
}
