package tn.esprit.studentmanagement.enrollmentservice.dto;

import tn.esprit.studentmanagement.enrollmentservice.entities.Status;
import tn.esprit.studentmanagement.enrollmentservice.query.EnrollmentView;

import java.time.LocalDate;

/**
 * Composition d'API sur 3 sources : l'inscription (vue de lecture enrollment_view)
 * + l'étudiant (student-service) + le cours (course-service).
 *
 * partial = true : réponse DÉGRADÉE, au moins une source distante était indisponible
 * et a été remplacée par une valeur de fallback ("INDISPONIBLE").
 */
public record EnrollmentDetailsDTO(
        String enrollmentId,
        LocalDate enrollmentDate,
        Double grade,
        Status status,
        StudentDTO student,
        CourseDTO course,
        boolean partial
) {
    public static EnrollmentDetailsDTO of(EnrollmentView v, StudentDTO student, CourseDTO course) {
        return new EnrollmentDetailsDTO(v.getEnrollmentId(), v.getEnrollmentDate(), v.getGrade(),
                v.getStatus(), student, course, student.isUnavailable() || course.isUnavailable());
    }
}
