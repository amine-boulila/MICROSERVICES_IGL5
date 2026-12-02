package tn.esprit.studentmanagement.enrollmentservice.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** COMMANDE : l'étudiant abandonne le cours. */
public record DropEnrollmentCommand(
        @TargetAggregateIdentifier String enrollmentId
) {
}
