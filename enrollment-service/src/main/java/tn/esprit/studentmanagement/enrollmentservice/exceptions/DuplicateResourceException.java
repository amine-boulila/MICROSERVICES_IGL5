package tn.esprit.studentmanagement.enrollmentservice.exceptions;

/** Levée quand une règle d'unicité métier est violée (ex. étudiant déjà inscrit à ce cours). */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
