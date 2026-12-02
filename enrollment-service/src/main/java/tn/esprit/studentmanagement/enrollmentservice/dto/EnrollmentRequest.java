package tn.esprit.studentmanagement.enrollmentservice.dto;

import jakarta.validation.constraints.NotNull;

/** Corps de POST /enrollments : seuls l'étudiant et le cours sont fournis par le client. */
public record EnrollmentRequest(
        @NotNull(message = "Le studentId est obligatoire") Long studentId,
        @NotNull(message = "Le courseId est obligatoire") Long courseId
) {
}
