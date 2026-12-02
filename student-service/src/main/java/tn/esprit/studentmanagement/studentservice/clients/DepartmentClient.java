package tn.esprit.studentmanagement.studentservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.studentmanagement.studentservice.dto.DepartmentDTO;

/**
 * Client HTTP DÉCLARATIF vers department-service.
 * On n'écrit que l'interface : Spring génère l'implémentation (un proxy) au démarrage.
 *
 * name = "department-service" : nom d'enregistrement dans Eureka, PAS une URL.
 *   1. Feign demande à Spring Cloud LoadBalancer une instance de "department-service"
 *   2. LoadBalancer consulte l'annuaire Eureka (en cache) et choisit une instance
 *   3. Feign envoie : GET http://<ip>:<port>/departments/{id}
 *
 * Erreurs : un 404 distant lève FeignException.NotFound ; un service injoignable
 * lève une autre FeignException (traduites dans StudentServiceImpl).
 */
@FeignClient(name = "department-service")
public interface DepartmentClient {

    // Même signature que DepartmentController.getById côté department-service
    @GetMapping("/departments/{id}")
    DepartmentDTO getDepartmentById(@PathVariable("id") Long id);
}
