package edu.sge.anuncios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de ANUNCIOS y CALENDARIO ACADÉMICO (puerto 8086). */
@SpringBootApplication(scanBasePackages = "edu.sge")
public class AnunciosServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AnunciosServiceApplication.class, args);
    }
}
