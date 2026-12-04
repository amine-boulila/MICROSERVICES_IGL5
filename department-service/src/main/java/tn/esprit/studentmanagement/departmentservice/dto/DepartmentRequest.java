package tn.esprit.studentmanagement.departmentservice.dto;

import jakarta.validation.constraints.NotBlank;
import tn.esprit.studentmanagement.departmentservice.entities.Department;

/**
 * Corps des requêtes POST/PUT. On n'expose pas l'entité JPA en entrée (règle SonarQube java:S4684) :
 * le client ne peut remplir QUE ces champs (pas l'id ni un futur champ interne → pas de "mass assignment").
 */
public record DepartmentRequest(
        @NotBlank(message = "Le nom du département est obligatoire") String name,
        String location,
        String phone,
        String head) {

    public Department toEntity() {
        return new Department(null, name, location, phone, head);
    }
}
