package edu.sge.estudiantes.clientes;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/**
 * Cliente FEIGN: llama al auth-service como si fuera un método Java.
 * "auth-service" es el nombre con que ese servicio se registró en Eureka.
 */
@FeignClient(name = "auth-service")
public interface AuthCliente {

    @PostMapping("/api/auth/usuarios")
    Map<String, Object> crearUsuario(@RequestBody Map<String, Object> usuario);
}
