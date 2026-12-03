package edu.sge.notas;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

/** Cliente FEIGN hacia academico-service: datos de la sección y sus inscritos. */
@FeignClient(name = "academico-service")
public interface AcademicoCliente {

    @GetMapping("/api/academico/secciones/{id}")
    Map<String, Object> seccion(@PathVariable("id") int id);

    @GetMapping("/api/academico/secciones/{id}/estudiantes")
    List<Map<String, Object>> estudiantesDeSeccion(@PathVariable("id") int id);
}
