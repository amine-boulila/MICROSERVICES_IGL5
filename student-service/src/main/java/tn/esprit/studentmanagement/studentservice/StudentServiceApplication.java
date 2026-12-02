package tn.esprit.studentmanagement.studentservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microservice des étudiants.
 * Appelle department-service via OpenFeign pour valider le departmentId
 * et pour enrichir les détails d'un étudiant.
 */
@SpringBootApplication
@EnableFeignClients // scanne les interfaces @FeignClient et génère un proxy HTTP pour chacune
public class StudentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(StudentServiceApplication.class, args);
    }
}
