package edu.sge.academico;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/** Cliente FEIGN hacia facturacion-service. */
@FeignClient(name = "facturacion-service")
public interface FacturacionCliente {

    @GetMapping("/api/facturacion/estado/{estudianteId}")
    Map<String, Object> estadoCuenta(@PathVariable("estudianteId") int estudianteId);

    @PostMapping("/api/facturacion/facturas")
    Map<String, Object> crearFactura(@RequestBody Map<String, Object> factura);
}
