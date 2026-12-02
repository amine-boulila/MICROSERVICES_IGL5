package tn.esprit.studentmanagement.configserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Serveur de configuration centralisée.
 * Lit les fichiers du dossier config-repo/ du dépôt GitHub et les sert en HTTP :
 *   GET /{application}/{profile}[/{label}]   ex. /student-service/default/main
 * Chaque microservice récupère ainsi sa config au démarrage (spring.config.import).
 */
@SpringBootApplication
@EnableConfigServer // expose l'API REST de configuration
public class ConfigServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }
}
