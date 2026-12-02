package tn.esprit.studentmanagement.enrollmentservice.dto;

/** Copie locale des champs utiles d'un cours (renvoyé par course-service). Champs inconnus ignorés. */
public record CourseDTO(
        Long idCourse,
        String name,
        String code,
        int credit
) {
}
