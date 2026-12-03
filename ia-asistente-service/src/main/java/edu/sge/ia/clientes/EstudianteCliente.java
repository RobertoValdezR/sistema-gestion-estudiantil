package edu.sge.ia.clientes;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "estudiante-service", contextId = "iaEstudiante")
public interface EstudianteCliente {

    @GetMapping("/api/estudiantes/{id}")
    String estudiante(@PathVariable("id") int estudianteId);
}
