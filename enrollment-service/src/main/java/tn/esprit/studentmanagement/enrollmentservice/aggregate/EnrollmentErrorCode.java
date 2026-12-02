package tn.esprit.studentmanagement.enrollmentservice.aggregate;

/**
 * Codes d'erreur métier transmis dans les "details" d'une CommandExecutionException.
 *
 * Pourquoi ? Les commandes transitent par Axon Server : une exception Java levée dans
 * l'aggregate n'arrive PAS telle quelle chez l'appelant (seul un message est transmis).
 * Les "details" (sérialisés) permettent de retrouver la nature de l'erreur → code HTTP.
 */
public final class EnrollmentErrorCode {

    public static final String INVALID_GRADE = "INVALID_GRADE";                         // → 400
    public static final String INVALID_STATUS_TRANSITION = "INVALID_STATUS_TRANSITION"; // → 409

    private EnrollmentErrorCode() {
    }
}
