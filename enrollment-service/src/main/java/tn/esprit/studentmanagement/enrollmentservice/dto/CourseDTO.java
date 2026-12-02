package tn.esprit.studentmanagement.enrollmentservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** Copie locale des champs utiles d'un cours (renvoyé par course-service). Champs inconnus ignorés. */
public record CourseDTO(
        Long idCourse,
        String name,
        String code,
        int credit
) {
    public static final String UNAVAILABLE = "INDISPONIBLE";

    /** Valeur de remplacement utilisée par le fallback quand course-service ne répond pas. */
    public static CourseDTO unavailable(Long id) {
        return new CourseDTO(id, UNAVAILABLE, UNAVAILABLE, 0);
    }

    @JsonIgnore // méthode utilitaire, pas un champ JSON
    public boolean isUnavailable() {
        return UNAVAILABLE.equals(code);
    }
}
