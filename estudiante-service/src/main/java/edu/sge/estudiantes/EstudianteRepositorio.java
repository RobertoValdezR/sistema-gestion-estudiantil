package edu.sge.estudiantes;

import edu.sge.comun.SpEjecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Acceso a datos del esquema "estudiantes": SOLO stored procedures. */
@Repository
public class EstudianteRepositorio {

    private final SpEjecutor sp;

    public EstudianteRepositorio(SpEjecutor sp) {
        this.sp = sp;
    }

    // ---------- Solicitudes de inscripción ----------
    public Map<String, Object> insertarSolicitud(String nombre, String apellido, String cedula, String correo, String telefono,
                                                 LocalDate fechaNacimiento, int carreraId, int recintoId) {
        return sp.uno("estudiantes.sp_Solicitud_Insertar", nombre, apellido, cedula, correo, telefono, fechaNacimiento, carreraId, recintoId);
    }

    public List<Map<String, Object>> listarSolicitudes(String estado) {
        return sp.lista("estudiantes.sp_Solicitud_Listar", estado);
    }

    public Map<String, Object> solicitudPorId(int id) {
        return sp.uno("estudiantes.sp_Solicitud_ObtenerPorId", id);
    }

    public Map<String, Object> aprobarSolicitud(int id) {
        return sp.uno("estudiantes.sp_Solicitud_Aprobar", id);
    }

    public Map<String, Object> rechazarSolicitud(int id, String observacion) {
        return sp.uno("estudiantes.sp_Solicitud_Rechazar", id, observacion);
    }

    // ---------- Estudiantes ----------
    public List<Map<String, Object>> listar() {
        return sp.lista("estudiantes.sp_Estudiante_Listar");
    }

    public Map<String, Object> porId(int id) {
        return sp.uno("estudiantes.sp_Estudiante_ObtenerPorId", id);
    }

    public Map<String, Object> porMatricula(String matricula) {
        return sp.uno("estudiantes.sp_Estudiante_ObtenerPorMatricula", matricula);
    }

    public Map<String, Object> actualizar(int id, String nombre, String apellido, String correo, String telefono,
                                          int carreraId, int recintoId, String estado) {
        return sp.uno("estudiantes.sp_Estudiante_Actualizar", id, nombre, apellido, correo, telefono, carreraId, recintoId, estado);
    }

    public void eliminar(int id) {
        sp.ejecutar("estudiantes.sp_Estudiante_Eliminar", id);
    }
}
