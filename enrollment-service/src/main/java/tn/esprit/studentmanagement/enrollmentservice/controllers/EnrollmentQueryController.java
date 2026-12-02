package tn.esprit.studentmanagement.enrollmentservice.controllers;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentDetailsDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.EventHistoryEntry;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;
import tn.esprit.studentmanagement.enrollmentservice.query.EnrollmentView;
import tn.esprit.studentmanagement.enrollmentservice.services.EnrollmentQueryService;

import java.util.List;

/** API des REQUÊTES (lecture) : des QUESTIONS, traitées par les @QueryHandler du modèle de lecture. */
@RateLimiter(name = "enrollmentApi")
@RestController
@RequestMapping("/enrollments/queries")
@RequiredArgsConstructor
@Tag(name = "Enrollments – Queries", description = "Côté lecture (CQRS) : vue enrollment_view + historique d'événements")
public class EnrollmentQueryController {

    private final EnrollmentQueryService queryService;

    @GetMapping
    @Operation(summary = "FindAllEnrollmentsQuery (filtre optionnel ?status=ACTIVE)")
    public List<EnrollmentView> findAll(@RequestParam(required = false) Status status) {
        return queryService.findAll(status);
    }

    @GetMapping("/{id}")
    @Operation(summary = "FindEnrollmentByIdQuery (404 si absente de la vue)")
    public EnrollmentView findById(@PathVariable String id) {
        return queryService.findById(id);
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "FindEnrollmentsByStudentQuery")
    public List<EnrollmentView> findByStudent(@PathVariable Long studentId) {
        return queryService.findByStudent(studentId);
    }

    @GetMapping("/course/{courseId}")
    @Operation(summary = "FindEnrollmentsByCourseQuery")
    public List<EnrollmentView> findByCourse(@PathVariable Long courseId) {
        return queryService.findByCourse(courseId);
    }

    @GetMapping("/{id}/details")
    @Operation(summary = "Vue + étudiant + cours (Feign, réponse dégradée si un service est en panne)")
    public EnrollmentDetailsDTO details(@PathVariable String id) {
        return queryService.details(id);
    }

    @GetMapping("/{id}/events")
    @Operation(summary = "Historique des événements de l'inscription (lu dans l'event store)")
    public List<EventHistoryEntry> events(@PathVariable String id) {
        return queryService.history(id);
    }
}
