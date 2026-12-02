package tn.esprit.studentmanagement.courseservice.exceptions;

/** Levée quand une règle d'unicité métier est violée (ex. code de cours déjà utilisé). */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
