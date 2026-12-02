package tn.esprit.studentmanagement.departmentservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservice des départements.
 * Pas besoin de @EnableDiscoveryClient : la présence de spring-cloud-starter-netflix-eureka-client
 * dans le classpath suffit pour s'enregistrer dans Eureka (auto-configuration).
 */
@SpringBootApplication
public class DepartmentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DepartmentServiceApplication.class, args);
    }
}
