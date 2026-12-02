package tn.esprit.studentmanagement.enrollmentservice.aggregate;

import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import tn.esprit.studentmanagement.enrollmentservice.commands.AssignGradeCommand;
import tn.esprit.studentmanagement.enrollmentservice.commands.DropEnrollmentCommand;
import tn.esprit.studentmanagement.enrollmentservice.commands.EnrollStudentCommand;
import tn.esprit.studentmanagement.enrollmentservice.commands.WithdrawEnrollmentCommand;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;
import tn.esprit.studentmanagement.enrollmentservice.events.EnrollmentCreatedEvent;
import tn.esprit.studentmanagement.enrollmentservice.events.EnrollmentDroppedEvent;
import tn.esprit.studentmanagement.enrollmentservice.events.EnrollmentWithdrawnEvent;
import tn.esprit.studentmanagement.enrollmentservice.events.GradeAssignedEvent;

import java.time.LocalDate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * AGGREGATE (côté ÉCRITURE) : reçoit les commandes, applique les règles métier,
 * produit des ÉVÉNEMENTS. C'est la machine à états de l'étape 6, déplacée ici :
 *
 *                    ┌── note >= 10 ──▶ COMPLETED
 *   création ─▶ ACTIVE ── note <  10 ──▶ FAILED
 *                    ├── drop ────────▶ DROPPED
 *                    └── withdraw ────▶ WITHDRAWN
 *
 * EVENT SOURCING : l'état n'est PAS stocké. Pour traiter une commande, Axon recharge
 * l'aggregate en rejouant ses événements (@EventSourcingHandler), puis appelle le @CommandHandler.
 *
 * RÈGLE D'OR : un @CommandHandler DÉCIDE (vérifie, puis apply un événement) ;
 * un @EventSourcingHandler APPLIQUE (met à jour l'état), sans aucune vérification.
 */
@Aggregate
public class EnrollmentAggregate {

    public static final double PASSING_GRADE = 10.0;

    @AggregateIdentifier
    private String enrollmentId;
    private Long studentId;
    private Long courseId;
    private Status status;
    private Double grade;

    /** Constructeur vide exigé par Axon pour reconstruire l'aggregate à partir de ses événements. */
    protected EnrollmentAggregate() {
    }

    /**
     * Identifiant DÉTERMINISTE dérivé du couple (étudiant, cours).
     * Deux inscriptions identiques visent le MÊME aggregate : l'event store refuse de créer
     * deux fois le même flux d'événements → unicité garantie sans table ni contrainte SQL.
     */
    public static String idFor(Long studentId, Long courseId) {
        return "student-" + studentId + "-course-" + courseId;
    }

    // ============================== COMMAND HANDLERS ==============================

    /** Création : un @CommandHandler sur le CONSTRUCTEUR crée un nouvel aggregate. */
    @CommandHandler
    public EnrollmentAggregate(EnrollStudentCommand command) {
        apply(new EnrollmentCreatedEvent(command.enrollmentId(), command.studentId(), command.courseId(),
                LocalDate.now(), Status.ACTIVE));
    }

    @CommandHandler
    public void handle(AssignGradeCommand command) {
        if (command.grade() < 0 || command.grade() > 20) {
            throw error(EnrollmentErrorCode.INVALID_GRADE, "La note doit être comprise entre 0 et 20");
        }
        requireActive("noter");
        Status finalStatus = command.grade() >= PASSING_GRADE ? Status.COMPLETED : Status.FAILED;
        apply(new GradeAssignedEvent(enrollmentId, command.grade(), finalStatus));
    }

    @CommandHandler
    public void handle(DropEnrollmentCommand command) {
        requireActive("abandonner");
        apply(new EnrollmentDroppedEvent(enrollmentId));
    }

    @CommandHandler
    public void handle(WithdrawEnrollmentCommand command) {
        requireActive("retirer");
        apply(new EnrollmentWithdrawnEvent(enrollmentId));
    }

    // =========================== EVENT SOURCING HANDLERS ===========================
    // Appelés lors du apply(...) ET à chaque rechargement de l'aggregate (rejeu des événements).

    @EventSourcingHandler
    public void on(EnrollmentCreatedEvent event) {
        this.enrollmentId = event.enrollmentId();
        this.studentId = event.studentId();
        this.courseId = event.courseId();
        this.status = event.status();
    }

    @EventSourcingHandler
    public void on(GradeAssignedEvent event) {
        this.grade = event.grade();
        this.status = event.status();
    }

    @EventSourcingHandler
    public void on(EnrollmentDroppedEvent event) {
        this.status = Status.DROPPED;
    }

    @EventSourcingHandler
    public void on(EnrollmentWithdrawnEvent event) {
        this.status = Status.WITHDRAWN;
    }

    // ================================== RÈGLES ==================================

    private void requireActive(String action) {
        if (status != Status.ACTIVE) {
            throw error(EnrollmentErrorCode.INVALID_STATUS_TRANSITION,
                    "Impossible de " + action + " l'inscription " + enrollmentId + " : statut " + status);
        }
    }

    /** CommandExecutionException + code dans les "details" : seule forme d'erreur qui traverse Axon Server. */
    private static CommandExecutionException error(String code, String message) {
        return new CommandExecutionException(message, null, code);
    }
}
