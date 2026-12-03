package edu.sge.facturacion;

import edu.sge.comun.Sesion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * PAGOS y RECIBOS.
 *
 *  POST /api/facturacion/pagos                      registrar pago (CAJERO/ADMIN) -> devuelve el recibo
 *  GET  /api/facturacion/recibos/estudiante/{id}    recibos de un estudiante
 *  GET  /api/facturacion/recibos/{id}               un recibo
 *  GET  /api/facturacion/recibos/{id}/pdf           descargar el recibo en PDF
 */
@RestController
@RequestMapping("/api/facturacion")
public class PagoController {

    private final FacturacionRepositorio repo;
    private final ReciboPdf pdf;

    public PagoController(FacturacionRepositorio repo, ReciboPdf pdf) {
        this.repo = repo;
        this.pdf = pdf;
    }

    public record PagoRequest(@NotNull Integer facturaId, @NotNull @Positive BigDecimal monto,
                              @NotBlank @Pattern(regexp = "EFECTIVO|TARJETA|TRANSFERENCIA") String metodo,
                              String referencia) {
    }

    /** El stored procedure hace todo en una transacción: pago + recibo + marcar factura PAGADA. */
    @PostMapping("/pagos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> pagar(@Valid @RequestBody PagoRequest r) {
        return repo.registrarPago(r.facturaId(), r.monto(), r.metodo(), r.referencia());
    }

    @GetMapping("/recibos/estudiante/{estudianteId}")
    public List<Map<String, Object>> recibos(@PathVariable int estudianteId) {
        return repo.recibosDe(estudianteId);
    }

    @GetMapping("/recibos/{id}")
    public Map<String, Object> recibo(@RequestHeader(value = Sesion.ROL, required = false) String rol,
                                      @RequestHeader(value = Sesion.ESTUDIANTE_ID, required = false) Integer miId,
                                      @PathVariable int id) {
        Map<String, Object> r = repo.recibo(id);
        Sesion.verificarPropietario(rol, miId, r.get("estudianteId"));
        return r;
    }

    @GetMapping("/recibos/{id}/pdf")
    public ResponseEntity<byte[]> reciboPdf(@RequestHeader(value = Sesion.ROL, required = false) String rol,
                                            @RequestHeader(value = Sesion.ESTUDIANTE_ID, required = false) Integer miId,
                                            @PathVariable int id) {
        Map<String, Object> r = repo.recibo(id);
        Sesion.verificarPropietario(rol, miId, r.get("estudianteId"));
        byte[] archivo = pdf.generar(r, repo.detalle((Integer) r.get("facturaId")));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + r.get("numero") + ".pdf\"")
                .body(archivo);
    }
}
