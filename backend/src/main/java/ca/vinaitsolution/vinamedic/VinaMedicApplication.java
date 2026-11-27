package ca.vinaitsolution.vinamedic;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Point d'entrée de la plateforme VinaMedic (monolithe modulaire, ADR 0001). */
@SpringBootApplication
@ConfigurationPropertiesScan
public class VinaMedicApplication {

    public static void main(String[] arguments) {
        SpringApplication.run(VinaMedicApplication.class, arguments);
    }
}
