package tn.esprit.studentmanagement.enrollmentservice.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** Corps de PUT /enrollments/{id}/grade. */
public record GradeRequest(
        @NotNull(message = "La note est obligatoire")
        @DecimalMin(value = "0", message = "La note doit être >= 0")
        @DecimalMax(value = "20", message = "La note doit être <= 20")
        Double grade
) {
}
