package tn.esprit.studentmanagement.studentservice.exceptions;

/** Levée quand une règle d'unicité métier est violée (ex. email déjà utilisé). */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
