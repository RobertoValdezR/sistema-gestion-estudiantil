package edu.sge.facturacion;

import edu.sge.comun.SpEjecutor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Acceso a datos del esquema "facturacion": SOLO stored procedures. */
@Repository
public class FacturacionRepositorio {

    private final SpEjecutor sp;

    public FacturacionRepositorio(SpEjecutor sp) {
        this.sp = sp;
    }

    // ---------- Conceptos ----------
    public List<Map<String, Object>> conceptos() { return sp.lista("facturacion.sp_Concepto_Listar"); }
    public Map<String, Object> concepto(int id) { return sp.uno("facturacion.sp_Concepto_ObtenerPorId", id); }
    public Map<String, Object> insertarConcepto(String codigo, String descripcion, BigDecimal monto) {
        return sp.uno("facturacion.sp_Concepto_Insertar", codigo, descripcion, monto);
    }
    public Map<String, Object> actualizarConcepto(int id, String codigo, String descripcion, BigDecimal monto, boolean activo) {
        return sp.uno("facturacion.sp_Concepto_Actualizar", id, codigo, descripcion, monto, activo);
    }
    public void eliminarConcepto(int id) { sp.ejecutar("facturacion.sp_Concepto_Eliminar", id); }

    // ---------- Facturas ----------
    public Map<String, Object> crearFactura(int estudianteId, String descripcion) {
        return sp.uno("facturacion.sp_Factura_Crear", estudianteId, descripcion);
    }
    public void agregarDetalle(int facturaId, String concepto, int cantidad, String descripcion) {
        sp.ejecutar("facturacion.sp_Factura_AgregarDetalle", facturaId, concepto, cantidad, descripcion);
    }
    public Map<String, Object> factura(int id) { return sp.uno("facturacion.sp_Factura_ObtenerPorId", id); }
    public List<Map<String, Object>> detalle(int facturaId) { return sp.lista("facturacion.sp_Factura_Detalle", facturaId); }
    public List<Map<String, Object>> facturasDe(int estudianteId) { return sp.lista("facturacion.sp_Factura_PorEstudiante", estudianteId); }
    public List<Map<String, Object>> facturas(String estado) { return sp.lista("facturacion.sp_Factura_Listar", estado); }
    public Map<String, Object> anular(int id) { return sp.uno("facturacion.sp_Factura_Anular", id); }

    // ---------- Pagos y recibos ----------
    public Map<String, Object> registrarPago(int facturaId, BigDecimal monto, String metodo, String referencia) {
        return sp.uno("facturacion.sp_Pago_Registrar", facturaId, monto, metodo, referencia);
    }
    public Map<String, Object> recibo(int id) { return sp.uno("facturacion.sp_Recibo_ObtenerPorId", id); }
    public List<Map<String, Object>> recibosDe(int estudianteId) { return sp.lista("facturacion.sp_Recibo_PorEstudiante", estudianteId); }

    // ---------- Estado de cuenta ----------
    public Map<String, Object> estadoCuenta(int estudianteId) { return sp.uno("facturacion.sp_EstadoCuenta", estudianteId); }
}
