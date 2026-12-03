package edu.sge.estudiantes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** Microservicio de ESTUDIANTES e INSCRIPCIÓN (puerto 8082). */
@SpringBootApplication(scanBasePackages = "edu.sge")
@EnableFeignClients
public class EstudianteServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(EstudianteServiceApplication.class, args);
    }
}
