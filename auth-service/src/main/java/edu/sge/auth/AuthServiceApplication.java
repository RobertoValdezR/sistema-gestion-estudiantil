package edu.sge.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Microservicio de AUTENTICACIÓN: usuarios, roles, login y tokens JWT (puerto 8081). */
@SpringBootApplication(scanBasePackages = "edu.sge")
@ConfigurationPropertiesScan
public class AuthServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
