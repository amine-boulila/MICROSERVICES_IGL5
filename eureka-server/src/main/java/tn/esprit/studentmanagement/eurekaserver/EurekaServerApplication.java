package tn.esprit.studentmanagement.eurekaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Serveur de découverte (Service Discovery).
 * Les microservices s'y enregistrent au démarrage (register), envoient un heartbeat
 * toutes les 30 s, et récupèrent l'annuaire pour trouver les autres services par leur nom.
 */
@SpringBootApplication
@EnableEurekaServer // active le registre Eureka + le tableau de bord sur http://localhost:8761
public class EurekaServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
    }
}
