package tn.esprit.studentmanagement.enrollmentservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** Copie locale des champs utiles d'un étudiant (renvoyé par student-service). Champs inconnus ignorés. */
public record StudentDTO(
        Long idStudent,
        String firstName,
        String lastName,
        String email,
        Long departmentId
) {
    public static final String UNAVAILABLE = "INDISPONIBLE";

    /** Valeur de remplacement utilisée par le fallback quand student-service ne répond pas. */
    public static StudentDTO unavailable(Long id) {
        return new StudentDTO(id, UNAVAILABLE, UNAVAILABLE, null, null);
    }

    @JsonIgnore // méthode utilitaire, pas un champ JSON
    public boolean isUnavailable() {
        return UNAVAILABLE.equals(firstName);
    }
}
