package edu.sge.ia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** Microservicio ASISTENTE IA: responde preguntas institucionales de los estudiantes (puerto 8087). */
@SpringBootApplication(scanBasePackages = "edu.sge")
@EnableFeignClients
public class IaAsistenteServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(IaAsistenteServiceApplication.class, args);
    }
}
