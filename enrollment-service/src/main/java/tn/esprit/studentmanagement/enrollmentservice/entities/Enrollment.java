package tn.esprit.studentmanagement.enrollmentservice.entities;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.InvalidStatusTransitionException;

import java.time.LocalDate;

/**
 * MODÈLE RICHE (approche DDD) : les règles métier vivent DANS l'entité.
 * Pas de setters publics : l'état ne change qu'à travers des méthodes métier
 * (assignGrade, drop, withdraw) qui vérifient les transitions autorisées.
 * → À l'étape 10 (CQRS), ces méthodes deviendront les @CommandHandler de l'Aggregate.
 *
 * Différences avec le monolithe : @ManyToOne Student/Course → Long studentId / courseId.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"studentId", "courseId"})) // pas de double inscription
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // constructeur vide réservé à JPA
@ToString
public class Enrollment {

    public static final double PASSING_GRADE = 10.0;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idEnrollment;

    private LocalDate enrollmentDate;

    private Double grade; // null tant que l'inscription n'est pas notée

    @Enumerated(EnumType.STRING)
    private Status status;

    private Long studentId; // référence vers student-service
    private Long courseId;  // référence vers course-service

    /** Fabrique : une nouvelle inscription est toujours ACTIVE, datée du jour, sans note. */
    public static Enrollment create(Long studentId, Long courseId) {
        Enrollment e = new Enrollment();
        e.studentId = studentId;
        e.courseId = courseId;
        e.enrollmentDate = LocalDate.now();
        e.status = Status.ACTIVE;
        return e;
    }

    /** Attribue la note ; le statut final en découle (>= 10 : COMPLETED, sinon FAILED). */
    public void assignGrade(double grade) {
        if (grade < 0 || grade > 20) {
            throw new IllegalArgumentException("La note doit être comprise entre 0 et 20");
        }
        requireActive("noter");
        this.grade = grade;
        this.status = grade >= PASSING_GRADE ? Status.COMPLETED : Status.FAILED;
    }

    /** Abandon du cours par l'étudiant. */
    public void drop() {
        requireActive("abandonner");
        this.status = Status.DROPPED;
    }

    /** Retrait administratif de l'inscription. */
    public void withdraw() {
        requireActive("retirer");
        this.status = Status.WITHDRAWN;
    }

    private void requireActive(String action) {
        if (status != Status.ACTIVE) {
            throw new InvalidStatusTransitionException(
                    "Impossible de " + action + " l'inscription " + idEnrollment + " : statut " + status);
        }
    }
}
