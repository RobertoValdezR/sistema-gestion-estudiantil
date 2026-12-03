package edu.sge.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * EUREKA: el "directorio telefónico" de los microservicios.
 * Cada servicio se registra aquí con su nombre (ej. facturacion-service)
 * y los demás lo encuentran por ese nombre, sin conocer su puerto.
 * Panel web: http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer
public class DiscoveryServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServerApplication.class, args);
    }
}
