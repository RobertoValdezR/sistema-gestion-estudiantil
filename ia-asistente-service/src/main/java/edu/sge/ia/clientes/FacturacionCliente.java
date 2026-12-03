package edu.sge.ia.clientes;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "facturacion-service", contextId = "iaFacturacion")
public interface FacturacionCliente {

    @GetMapping("/api/facturacion/estado/{id}")
    String estadoCuenta(@PathVariable("id") int estudianteId);

    @GetMapping("/api/facturacion/facturas/estudiante/{id}")
    String facturas(@PathVariable("id") int estudianteId);

    @GetMapping("/api/facturacion/conceptos")
    String conceptos();
}
