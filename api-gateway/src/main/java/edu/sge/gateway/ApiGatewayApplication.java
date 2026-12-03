package edu.sge.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API GATEWAY: la única puerta de entrada al sistema (puerto 8080).
 *  - Sirve la interfaz web (carpeta resources/static).
 *  - Valida el token JWT y los permisos por rol (FiltroSeguridad).
 *  - Enruta cada /api/... al microservicio correcto usando Eureka (application.yml).
 */
@SpringBootApplication
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
