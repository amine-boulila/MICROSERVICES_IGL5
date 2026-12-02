package tn.esprit.studentmanagement.enrollmentservice.exceptions;

/**
 * Transition de statut interdite par la machine à états (ex. noter une inscription WITHDRAWN)
 * → 409 Conflict : la requête est bien formée mais incompatible avec l'état actuel de la ressource.
 */
public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
