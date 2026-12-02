package tn.esprit.studentmanagement.enrollmentservice.query;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;
import tn.esprit.studentmanagement.enrollmentservice.events.EnrollmentCreatedEvent;
import tn.esprit.studentmanagement.enrollmentservice.events.EnrollmentDroppedEvent;
import tn.esprit.studentmanagement.enrollmentservice.events.EnrollmentWithdrawnEvent;
import tn.esprit.studentmanagement.enrollmentservice.events.GradeAssignedEvent;
import tn.esprit.studentmanagement.enrollmentservice.query.Queries.FindAllEnrollmentsQuery;
import tn.esprit.studentmanagement.enrollmentservice.query.Queries.FindEnrollmentByIdQuery;
import tn.esprit.studentmanagement.enrollmentservice.query.Queries.FindEnrollmentsByCourseQuery;
import tn.esprit.studentmanagement.enrollmentservice.query.Queries.FindEnrollmentsByStudentQuery;

import java.time.Instant;

/**
 * PROJECTEUR (côté QUERY) :
 *  - @EventHandler : écoute les événements et met à jour le modèle de lecture (enrollment_view) ;
 *  - @QueryHandler : répond aux requêtes à partir de ce modèle.
 *
 * Processing group "enrollment-projection" : processeur d'événements de type "streaming",
 * qui mémorise sa position dans le flux (table token_entry). On peut REMETTRE CETTE POSITION
 * À ZÉRO pour rejouer tous les événements et reconstruire la vue (replay, voir @ResetHandler).
 *
 * Les événements arrivent APRÈS leur enregistrement : la vue est "cohérente à terme".
 */
@Slf4j
@Component
@ProcessingGroup(EnrollmentProjection.PROCESSING_GROUP)
@RequiredArgsConstructor
public class EnrollmentProjection {

    public static final String PROCESSING_GROUP = "enrollment-projection";

    private final EnrollmentViewRepository repository;

    // =============================== EVENT HANDLERS ===============================

    @EventHandler
    public void on(EnrollmentCreatedEvent event, @Timestamp Instant timestamp) {
        EnrollmentView view = new EnrollmentView();
        view.setEnrollmentId(event.enrollmentId());
        view.setStudentId(event.studentId());
        view.setCourseId(event.courseId());
        view.setEnrollmentDate(event.enrollmentDate());
        view.setStatus(event.status());
        view.setLastUpdated(timestamp);
        repository.save(view);
        log.info("[PROJECTION] {} créée ({})", event.enrollmentId(), event.status());
    }

    @EventHandler
    public void on(GradeAssignedEvent event, @Timestamp Instant timestamp) {
        update(event.enrollmentId(), timestamp, view -> {
            view.setGrade(event.grade());
            view.setStatus(event.status());
        });
    }

    @EventHandler
    public void on(EnrollmentDroppedEvent event, @Timestamp Instant timestamp) {
        update(event.enrollmentId(), timestamp, view -> view.setStatus(Status.DROPPED));
    }

    @EventHandler
    public void on(EnrollmentWithdrawnEvent event, @Timestamp Instant timestamp) {
        update(event.enrollmentId(), timestamp, view -> view.setStatus(Status.WITHDRAWN));
    }

    /** Appelé AVANT un replay : on vide la vue, qui sera reconstruite à partir de tous les événements. */
    @ResetHandler
    public void reset() {
        log.warn("[PROJECTION] Reset : suppression de enrollment_view avant rejeu des événements");
        repository.deleteAllInBatch();
    }

    private void update(String enrollmentId, Instant timestamp, java.util.function.Consumer<EnrollmentView> change) {
        repository.findById(enrollmentId).ifPresent(view -> {
            change.accept(view);
            view.setLastUpdated(timestamp);
            repository.save(view);
            log.info("[PROJECTION] {} → {}", enrollmentId, view.getStatus());
        });
    }

    // =============================== QUERY HANDLERS ===============================

    @QueryHandler
    public EnrollmentViews handle(FindAllEnrollmentsQuery query) {
        return new EnrollmentViews(query.status() == null ? repository.findAll() : repository.findByStatus(query.status()));
    }

    /** null si absente (le contrôleur demande ResponseTypes.optionalInstanceOf → Optional.empty()). */
    @QueryHandler
    public EnrollmentView handle(FindEnrollmentByIdQuery query) {
        return repository.findById(query.enrollmentId()).orElse(null);
    }

    @QueryHandler
    public EnrollmentViews handle(FindEnrollmentsByStudentQuery query) {
        return new EnrollmentViews(repository.findByStudentId(query.studentId()));
    }

    @QueryHandler
    public EnrollmentViews handle(FindEnrollmentsByCourseQuery query) {
        return new EnrollmentViews(repository.findByCourseId(query.courseId()));
    }
}
