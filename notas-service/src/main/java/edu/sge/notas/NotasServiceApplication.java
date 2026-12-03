package edu.sge.notas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** Microservicio de NOTAS: calificaciones e índice académico (puerto 8085). */
@SpringBootApplication(scanBasePackages = "edu.sge")
@EnableFeignClients
public class NotasServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(NotasServiceApplication.class, args);
    }
}
