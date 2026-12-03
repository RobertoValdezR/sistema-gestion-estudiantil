package edu.sge.ia.clientes;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "anuncios-service", contextId = "iaAnuncios")
public interface AnunciosCliente {

    @GetMapping("/api/anuncios/vigentes")
    String vigentes();

    @GetMapping("/api/anuncios/eventos/proximos")
    String eventosProximos();
}
