package tn.esprit.studentmanagement.enrollmentservice.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/**
 * COMMANDE : intention d'inscrire un étudiant à un cours (verbe à l'impératif).
 * Crée un nouvel aggregate : enrollmentId = "student-{studentId}-course-{courseId}".
 */
public record EnrollStudentCommand(
        @TargetAggregateIdentifier String enrollmentId,
        Long studentId,
        Long courseId
) {
}
