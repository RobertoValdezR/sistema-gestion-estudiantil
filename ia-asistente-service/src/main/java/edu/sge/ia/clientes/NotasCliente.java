package edu.sge.ia.clientes;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "notas-service", contextId = "iaNotas")
public interface NotasCliente {

    @GetMapping("/api/notas/estudiante/{id}")
    String notas(@PathVariable("id") int estudianteId);

    @GetMapping("/api/notas/estudiante/{id}/indice")
    String indice(@PathVariable("id") int estudianteId);
}
