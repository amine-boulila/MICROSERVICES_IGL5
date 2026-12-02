package tn.esprit.studentmanagement.enrollmentservice.dto;

/** Copie locale des champs utiles d'un étudiant (renvoyé par student-service). Champs inconnus ignorés. */
public record StudentDTO(
        Long idStudent,
        String firstName,
        String lastName,
        String email,
        Long departmentId
) {
}
