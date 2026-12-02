package tn.esprit.studentmanagement.enrollmentservice.events;

import tn.esprit.studentmanagement.enrollmentservice.entities.Status;

/** ÉVÉNEMENT : une note a été attribuée ; le statut final (COMPLETED / FAILED) en découle. */
public record GradeAssignedEvent(
        String enrollmentId,
        double grade,
        Status status
) {
}
