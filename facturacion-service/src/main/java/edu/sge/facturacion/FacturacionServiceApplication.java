package edu.sge.facturacion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** Microservicio de FACTURACIÓN: conceptos, facturas, pagos y recibos PDF (puerto 8084). */
@SpringBootApplication(scanBasePackages = "edu.sge")
@EnableFeignClients
public class FacturacionServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(FacturacionServiceApplication.class, args);
    }
}
