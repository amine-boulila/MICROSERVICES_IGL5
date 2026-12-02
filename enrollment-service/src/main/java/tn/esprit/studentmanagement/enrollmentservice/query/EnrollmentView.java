package tn.esprit.studentmanagement.enrollmentservice.query;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;

import java.time.Instant;
import java.time.LocalDate;

/**
 * MODÈLE DE LECTURE (côté QUERY), table MySQL enrollment_view.
 * Ce n'est PAS la source de vérité : c'est une PROJECTION construite à partir des événements.
 * On peut la supprimer et la reconstruire à tout moment (replay).
 * Forme libre, pensée pour la lecture (ici : un "instantané" de chaque inscription).
 */
@Entity
@Table(name = "enrollment_view", indexes = {
        @Index(name = "idx_view_student", columnList = "studentId"),
        @Index(name = "idx_view_course", columnList = "courseId")
})
@Getter
@Setter
@NoArgsConstructor
public class EnrollmentView {

    @Id
    private String enrollmentId; // "student-1-course-2"

    private Long studentId;
    private Long courseId;
    private LocalDate enrollmentDate;
    private Double grade;

    @Enumerated(EnumType.STRING)
    private Status status;

    private Instant lastUpdated; // horodatage du dernier événement appliqué
}
