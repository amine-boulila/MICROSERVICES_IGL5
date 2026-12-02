package tn.esprit.studentmanagement.enrollmentservice.services;

import lombok.RequiredArgsConstructor;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.stereotype.Service;
import tn.esprit.studentmanagement.enrollmentservice.dto.CourseDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentDetailsDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.EventHistoryEntry;
import tn.esprit.studentmanagement.enrollmentservice.dto.StudentDTO;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.enrollmentservice.query.EnrollmentView;
import tn.esprit.studentmanagement.enrollmentservice.query.EnrollmentViews;
import tn.esprit.studentmanagement.enrollmentservice.query.Queries.FindAllEnrollmentsQuery;
import tn.esprit.studentmanagement.enrollmentservice.query.Queries.FindEnrollmentByIdQuery;
import tn.esprit.studentmanagement.enrollmentservice.query.Queries.FindEnrollmentsByCourseQuery;
import tn.esprit.studentmanagement.enrollmentservice.query.Queries.FindEnrollmentsByStudentQuery;

import java.util.List;

/**
 * CÔTÉ LECTURE — envoi des requêtes via le QueryGateway (traitées par les @QueryHandler
 * d'EnrollmentProjection), plus deux lectures particulières :
 *  - les détails (vue + étudiant + cours via Feign, fallback dégradé de l'étape 7) ;
 *  - l'historique des événements, lu directement dans l'event store (audit / Event Sourcing).
 */
@Service
@RequiredArgsConstructor
public class EnrollmentQueryService {

    private final QueryGateway queryGateway;
    private final EventStore eventStore;
    private final RemoteDataService remoteDataService;

    public List<EnrollmentView> findAll(Status status) {
        return queryGateway.query(new FindAllEnrollmentsQuery(status),
                ResponseTypes.instanceOf(EnrollmentViews.class)).join().items();
    }

    public EnrollmentView findById(String enrollmentId) {
        return queryGateway.query(new FindEnrollmentByIdQuery(enrollmentId),
                        ResponseTypes.optionalInstanceOf(EnrollmentView.class)).join()
                .orElseThrow(() -> new ResourceNotFoundException("Inscription introuvable : id=" + enrollmentId));
    }

    public List<EnrollmentView> findByStudent(Long studentId) {
        return queryGateway.query(new FindEnrollmentsByStudentQuery(studentId),
                ResponseTypes.instanceOf(EnrollmentViews.class)).join().items();
    }

    public List<EnrollmentView> findByCourse(Long courseId) {
        return queryGateway.query(new FindEnrollmentsByCourseQuery(courseId),
                ResponseTypes.instanceOf(EnrollmentViews.class)).join().items();
    }

    public EnrollmentDetailsDTO details(String enrollmentId) {
        EnrollmentView view = findById(enrollmentId);
        // LECTURE → variantes "OrFallback" : réponse dégradée (partial=true) si un service est en panne
        StudentDTO student = remoteDataService.getStudentOrFallback(view.getStudentId());
        CourseDTO course = remoteDataService.getCourseOrFallback(view.getCourseId());
        return EnrollmentDetailsDTO.of(view, student, course);
    }

    /** EVENT SOURCING : l'historique complet, rejoué depuis l'event store (pas depuis la vue). */
    public List<EventHistoryEntry> history(String enrollmentId) {
        List<EventHistoryEntry> events = eventStore.readEvents(enrollmentId).asStream()
                .map(e -> new EventHistoryEntry(e.getSequenceNumber(), e.getPayloadType().getSimpleName(),
                        e.getTimestamp(), e.getPayload()))
                .toList();
        if (events.isEmpty()) {
            throw new ResourceNotFoundException("Aucun événement pour l'inscription " + enrollmentId);
        }
        return events;
    }
}
