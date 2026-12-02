package tn.esprit.studentmanagement.enrollmentservice.events;

/** ÉVÉNEMENT : l'étudiant a abandonné le cours (statut DROPPED). */
public record EnrollmentDroppedEvent(
        String enrollmentId
) {
}
