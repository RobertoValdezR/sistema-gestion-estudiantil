package edu.sge.facturacion;

import edu.sge.comun.Sesion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * FACTURAS (cabecera + detalle), CONCEPTOS y ESTADO DE CUENTA.
 *
 *  POST /api/facturacion/facturas                    crear factura con sus líneas (CAJERO/ADMIN y otros servicios)
 *  GET  /api/facturacion/facturas?estado=            todas (CAJERO/ADMIN)
 *  GET  /api/facturacion/facturas/{id}               con detalle
 *  GET  /api/facturacion/facturas/estudiante/{id}    las de un estudiante
 *  PUT  /api/facturacion/facturas/{id}/anular
 *  GET  /api/facturacion/estado/{estudianteId}       balance e inscripción pagada
 *  CRUD /api/facturacion/conceptos
 */
@RestController
@RequestMapping("/api/facturacion")
public class FacturaController {

    private final FacturacionRepositorio repo;

    public FacturaController(FacturacionRepositorio repo) {
        this.repo = repo;
    }

    public record Linea(@NotBlank String concepto, @NotNull @Positive Integer cantidad, String descripcion) {
    }

    public record FacturaRequest(@NotNull Integer estudianteId, @NotBlank String descripcion, @NotEmpty List<@Valid Linea> lineas) {
    }

    public record ConceptoRequest(@NotBlank @Size(max = 10) String codigo, @NotBlank String descripcion,
                                  @NotNull @PositiveOrZero BigDecimal monto, Boolean activo) {
    }

    // ---------- Facturas ----------

    /** Cabecera + líneas en una sola TRANSACCIÓN: si una línea falla, no queda la factura a medias. */
    @PostMapping("/facturas")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, Object> crear(@Valid @RequestBody FacturaRequest r) {
        Map<String, Object> cabecera = repo.crearFactura(r.estudianteId(), r.descripcion());
        int id = (Integer) cabecera.get("id");
        for (Linea l : r.lineas()) {
            repo.agregarDetalle(id, l.concepto(), l.cantidad(), l.descripcion());
        }
        return conDetalle(id);
    }

    @GetMapping("/facturas")
    public List<Map<String, Object>> listar(@RequestParam(required = false) String estado) {
        return repo.facturas(estado);
    }

    @GetMapping("/facturas/{id}")
    public Map<String, Object> obtener(@RequestHeader(value = Sesion.ROL, required = false) String rol,
                                       @RequestHeader(value = Sesion.ESTUDIANTE_ID, required = false) Integer miId,
                                       @PathVariable int id) {
        Map<String, Object> f = conDetalle(id);
        Sesion.verificarPropietario(rol, miId, f.get("estudianteId"));
        return f;
    }

    @GetMapping("/facturas/estudiante/{estudianteId}")
    public List<Map<String, Object>> deEstudiante(@PathVariable int estudianteId) {
        return repo.facturasDe(estudianteId);
    }

    @PutMapping("/facturas/{id}/anular")
    public Map<String, Object> anular(@PathVariable int id) {
        return repo.anular(id);
    }

    private Map<String, Object> conDetalle(int id) {
        Map<String, Object> f = new LinkedHashMap<>(repo.factura(id));
        f.put("detalle", repo.detalle(id));
        return f;
    }

    // ---------- Estado de cuenta ----------
    @GetMapping("/estado/{estudianteId}")
    public Map<String, Object> estado(@PathVariable int estudianteId) {
        return repo.estadoCuenta(estudianteId);
    }

    // ---------- Conceptos ----------
    @GetMapping("/conceptos")
    public List<Map<String, Object>> conceptos() {
        return repo.conceptos();
    }

    @GetMapping("/conceptos/{id}")
    public Map<String, Object> concepto(@PathVariable int id) {
        return repo.concepto(id);
    }

    @PostMapping("/conceptos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearConcepto(@Valid @RequestBody ConceptoRequest r) {
        return repo.insertarConcepto(r.codigo(), r.descripcion(), r.monto());
    }

    @PutMapping("/conceptos/{id}")
    public Map<String, Object> actualizarConcepto(@PathVariable int id, @Valid @RequestBody ConceptoRequest r) {
        return repo.actualizarConcepto(id, r.codigo(), r.descripcion(), r.monto(), r.activo() == null || r.activo());
    }

    @DeleteMapping("/conceptos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarConcepto(@PathVariable int id) {
        repo.eliminarConcepto(id);
    }
}
