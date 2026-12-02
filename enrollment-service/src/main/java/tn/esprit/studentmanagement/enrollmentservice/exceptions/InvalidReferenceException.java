package tn.esprit.studentmanagement.enrollmentservice.exceptions;

/**
 * La requête référence une ressource d'un AUTRE service qui n'existe pas
 * (ex. studentId inconnu de student-service) → 400 Bad Request :
 * c'est la requête du client qui est invalide, pas notre service qui manque une ressource.
 */
public class InvalidReferenceException extends RuntimeException {
    public InvalidReferenceException(String message) {
        super(message);
    }
}
