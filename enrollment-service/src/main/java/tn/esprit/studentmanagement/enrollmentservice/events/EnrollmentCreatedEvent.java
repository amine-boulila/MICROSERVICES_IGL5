package tn.esprit.studentmanagement.enrollmentservice.events;

import tn.esprit.studentmanagement.enrollmentservice.entities.Status;

import java.time.LocalDate;

/**
 * ÉVÉNEMENT : un fait qui S'EST PRODUIT (participe passé), immuable.
 * Stocké pour toujours dans Axon Server ; c'est la source de vérité.
 */
public record EnrollmentCreatedEvent(
        String enrollmentId,
        Long studentId,
        Long courseId,
        LocalDate enrollmentDate,
        Status status
) {
}
