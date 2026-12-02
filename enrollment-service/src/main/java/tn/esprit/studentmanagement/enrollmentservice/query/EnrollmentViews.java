package tn.esprit.studentmanagement.enrollmentservice.query;

import java.util.List;

/**
 * Enveloppe des réponses "liste" des @QueryHandler.
 *
 * Pourquoi ? Les réponses aux requêtes transitent par Axon Server, donc sont SÉRIALISÉES (Jackson).
 * Une List<EnrollmentView> brute perd le type de ses éléments (effacement des génériques Java) :
 * Jackson la reconstruit en liste de Map, qu'Axon refuse de convertir. Avec un champ TYPÉ,
 * Jackson sait reconstruire des EnrollmentView.
 */
public record EnrollmentViews(List<EnrollmentView> items) {
}
