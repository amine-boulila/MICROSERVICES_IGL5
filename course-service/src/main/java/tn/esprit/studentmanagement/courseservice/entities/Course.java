package tn.esprit.studentmanagement.courseservice.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Différence avec le monolithe : plus de @OneToMany List<Enrollment>.
 * Les inscriptions vivent dans enrollment_db (enrollment-service).
 */
@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idCourse;

    @NotBlank(message = "Le nom du cours est obligatoire")
    private String name;

    @NotBlank(message = "Le code du cours est obligatoire")
    @Column(unique = true) // contrainte d'unicité aussi en base (filet de sécurité)
    private String code;           // exemple : CS101

    @Min(value = 1, message = "Un cours vaut au moins 1 crédit")
    private int credit;            // nombre de crédits

    private String description;
}
