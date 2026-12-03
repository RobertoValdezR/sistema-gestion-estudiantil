package edu.sge.auth;

import edu.sge.comun.SpEjecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Acceso a datos de usuarios: SOLO llama stored procedures del esquema auth. */
@Repository
public class UsuarioRepositorio {

    private final SpEjecutor sp;

    public UsuarioRepositorio(SpEjecutor sp) {
        this.sp = sp;
    }

    public Optional<Map<String, Object>> buscarPorNombre(String nombreUsuario) {
        return sp.lista("auth.sp_Usuario_ObtenerPorNombre", nombreUsuario).stream().findFirst();
    }

    public List<Map<String, Object>> listar() {
        return sp.lista("auth.sp_Usuario_Listar");
    }

    public Map<String, Object> insertar(String usuario, String claveHash, String nombre, String correo, String rol, Integer estudianteId) {
        return sp.uno("auth.sp_Usuario_Insertar", usuario, claveHash, nombre, correo, rol, estudianteId);
    }

    public Map<String, Object> actualizar(int id, String nombre, String correo, String rol, boolean activo) {
        return sp.uno("auth.sp_Usuario_Actualizar", id, nombre, correo, rol, activo);
    }

    public void cambiarClave(String usuario, String claveHash) {
        sp.ejecutar("auth.sp_Usuario_CambiarClave", usuario, claveHash);
    }

    public void eliminar(int id) {
        sp.ejecutar("auth.sp_Usuario_Eliminar", id);
    }
}
