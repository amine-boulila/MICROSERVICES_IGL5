package tn.esprit.studentmanagement.enrollmentservice.exceptions;

/**
 * Le service distant a répondu 200, mais avec des données incohérentes ou corrompues
 * (id différent de celui demandé, champs obligatoires vides, valeurs impossibles...).
 * Compte comme un ÉCHEC pour le retry et le circuit breaker (défaillance "réponse incorrecte").
 */
public class InvalidRemoteResponseException extends RuntimeException {
    public InvalidRemoteResponseException(String message) {
        super(message);
    }
}
