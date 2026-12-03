package edu.sge.ia.clientes;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** La IA recibe el JSON tal cual (String) y se lo pasa al modelo como contexto. */
@FeignClient(name = "academico-service", contextId = "iaAcademico")
public interface AcademicoCliente {

    @GetMapping("/api/academico/recintos")
    String recintos();

    @GetMapping("/api/academico/periodos/activo")
    String periodoActivo();

    @GetMapping("/api/academico/secciones/disponibles")
    String seccionesDisponibles();

    @GetMapping("/api/academico/selecciones/estudiante/{id}")
    String selecciones(@PathVariable("id") int estudianteId);
}
