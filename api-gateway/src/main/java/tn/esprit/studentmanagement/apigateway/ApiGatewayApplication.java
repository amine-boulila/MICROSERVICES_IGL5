package tn.esprit.studentmanagement.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway : point d'entrée unique (port 8080).
 * Aucune annotation spéciale : le starter gateway + la config des routes suffisent.
 * Les routes (config-repo/api-gateway.yml) redirigent /api/** vers les microservices via Eureka.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
