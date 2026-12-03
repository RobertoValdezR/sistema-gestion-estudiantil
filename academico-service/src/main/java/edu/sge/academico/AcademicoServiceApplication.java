package edu.sge.academico;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** Microservicio ACADÉMICO: recintos (geolocalización), aulas, carreras, materias, secciones y selección (puerto 8083). */
@SpringBootApplication(scanBasePackages = "edu.sge")
@EnableFeignClients
public class AcademicoServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AcademicoServiceApplication.class, args);
    }
}
