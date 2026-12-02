package tn.esprit.studentmanagement.enrollmentservice.dto;

import java.time.Instant;

/** Un événement de l'historique d'une inscription, tel que stocké dans l'event store. */
public record EventHistoryEntry(
        long sequenceNumber,   // position dans le flux de l'aggregate (0, 1, 2...)
        String type,           // EnrollmentCreatedEvent, GradeAssignedEvent...
        Instant timestamp,
        Object payload         // contenu de l'événement
) {
}
