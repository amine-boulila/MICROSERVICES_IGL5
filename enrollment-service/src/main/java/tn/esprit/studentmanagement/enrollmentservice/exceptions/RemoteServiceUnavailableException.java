package tn.esprit.studentmanagement.enrollmentservice.exceptions;

/**
 * Un microservice dont on dépend est injoignable ou en erreur → 503 Service Unavailable.
 * (À l'étape 7, Resilience4j ajoutera retry / circuit breaker / fallback devant ce cas.)
 */
public class RemoteServiceUnavailableException extends RuntimeException {
    public RemoteServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
