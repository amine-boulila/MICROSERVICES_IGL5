package tn.esprit.studentmanagement.enrollmentservice.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** COMMANDE : retrait administratif de l'inscription. */
public record WithdrawEnrollmentCommand(
        @TargetAggregateIdentifier String enrollmentId
) {
}
