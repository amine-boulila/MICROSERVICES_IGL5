package tn.esprit.studentmanagement.enrollmentservice.query;

import tn.esprit.studentmanagement.enrollmentservice.entities.Status;

/**
 * REQUÊTES (côté QUERY) : des QUESTIONS, envoyées via le QueryGateway
 * et traitées par un @QueryHandler (EnrollmentProjection).
 * Chaque requête porte au moins un champ : elles sont sérialisées pour transiter par Axon Server.
 */
public final class Queries {

    private Queries() {
    }

    /** Toutes les inscriptions, ou seulement celles d'un statut (status = null → toutes). */
    public record FindAllEnrollmentsQuery(Status status) {
    }

    public record FindEnrollmentByIdQuery(String enrollmentId) {
    }

    public record FindEnrollmentsByStudentQuery(Long studentId) {
    }

    public record FindEnrollmentsByCourseQuery(Long courseId) {
    }
}
