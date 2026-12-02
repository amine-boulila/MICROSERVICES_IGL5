package tn.esprit.studentmanagement.enrollmentservice.dto;

import tn.esprit.studentmanagement.enrollmentservice.entities.Enrollment;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;

import java.time.LocalDate;

/**
 * Composition d'API sur 3 sources : l'inscription (enrollment_db)
 * + l'étudiant (student-service) + le cours (course-service).
 *
 * partial = true : réponse DÉGRADÉE, au moins une source distante était indisponible
 * et a été remplacée par une valeur de fallback ("INDISPONIBLE").
 */
public record EnrollmentDetailsDTO(
        Long idEnrollment,
        LocalDate enrollmentDate,
        Double grade,
        Status status,
        StudentDTO student,
        CourseDTO course,
        boolean partial
) {
    public static EnrollmentDetailsDTO of(Enrollment e, StudentDTO student, CourseDTO course) {
        return new EnrollmentDetailsDTO(e.getIdEnrollment(), e.getEnrollmentDate(), e.getGrade(),
                e.getStatus(), student, course, student.isUnavailable() || course.isUnavailable());
    }
}
