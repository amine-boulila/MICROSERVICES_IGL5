package tn.esprit.studentmanagement.enrollmentservice.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** COMMANDE : attribuer une note (0-20) à une inscription. */
public record AssignGradeCommand(
        @TargetAggregateIdentifier String enrollmentId,
        double grade
) {
}
