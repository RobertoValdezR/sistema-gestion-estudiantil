package edu.sge.estudiantes.clientes;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/** Cliente FEIGN hacia facturacion-service. */
@FeignClient(name = "facturacion-service")
public interface FacturacionCliente {

    @PostMapping("/api/facturacion/facturas")
    Map<String, Object> crearFactura(@RequestBody Map<String, Object> factura);
}
