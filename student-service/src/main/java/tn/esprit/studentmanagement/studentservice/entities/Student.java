package tn.esprit.studentmanagement.studentservice.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import lombok.*;

import java.time.LocalDate;

/**
 * Différences avec le monolithe :
 *  - @ManyToOne Department  →  Long departmentId : le département vit dans department_db,
 *    on ne garde que sa référence. Son existence est vérifiée via Feign à l'écriture.
 *  - plus de @OneToMany List<Enrollment> : les inscriptions appartiennent à enrollment-service.
 */
@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idStudent;

    @NotBlank(message = "Le prénom est obligatoire")
    private String firstName;

    @NotBlank(message = "Le nom est obligatoire")
    private String lastName;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format d'email invalide")
    @Column(unique = true)
    private String email;

    private String phone;

    @Past(message = "La date de naissance doit être dans le passé")
    private LocalDate dateOfBirth;

    private String address;

    @NotNull(message = "Le departmentId est obligatoire")
    private Long departmentId; // référence vers department-service (pas de clé étrangère possible)
}
