package tn.esprit.studentmanagement.departmentservice.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Différence avec le monolithe : plus de @OneToMany List<Student>.
 * Les étudiants vivent dans student_db (student-service) ; on ne peut pas faire
 * de jointure entre deux bases. La liste des étudiants d'un département sera
 * exposée par student-service : GET /students/department/{id}.
 */
@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idDepartment;

    @NotBlank(message = "Le nom du département est obligatoire")
    private String name;

    private String location;
    private String phone;
    private String head; // chef de département
}
