package edu.sge.facturacion;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

/** Cliente FEIGN hacia estudiante-service (para poner el nombre en el recibo). */
@FeignClient(name = "estudiante-service")
public interface EstudianteCliente {

    @GetMapping("/api/estudiantes/{id}")
    Map<String, Object> estudiante(@PathVariable("id") int id);
}
