package tn.esprit.studentmanagement.enrollmentservice.events;

/** ÉVÉNEMENT : l'inscription a été retirée (statut WITHDRAWN). */
public record EnrollmentWithdrawnEvent(
        String enrollmentId
) {
}
