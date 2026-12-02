package tn.esprit.studentmanagement.enrollmentservice.controllers;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentDetailsDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentRequest;
import tn.esprit.studentmanagement.enrollmentservice.dto.GradeRequest;
import tn.esprit.studentmanagement.enrollmentservice.entities.Enrollment;
import tn.esprit.studentmanagement.enrollmentservice.services.IEnrollmentService;

import java.util.List;

/**
 * Pas de PUT générique "remplacer l'inscription" : on expose des ACTIONS MÉTIER
 * (inscrire, noter, abandonner, retirer) qui respectent la machine à états.
 *
 * RATE LIMITER sur toute la classe : au plus 5 requêtes/seconde sur l'API (tous clients confondus).
 * La 6e requête de la même seconde reçoit 429 Too Many Requests (exception RequestNotPermitted).
 */
@RateLimiter(name = "enrollmentApi")
@RestController
@RequestMapping("/enrollments")
@RequiredArgsConstructor
@Tag(name = "Enrollments", description = "Inscriptions des étudiants aux cours")
public class EnrollmentController {

    private final IEnrollmentService enrollmentService;

    // ---------------------------- Lectures ----------------------------

    @GetMapping
    @Operation(summary = "Lister toutes les inscriptions")
    public List<Enrollment> getAll() {
        return enrollmentService.getAllEnrollments();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer une inscription (404 si inexistante)")
    public Enrollment getById(@PathVariable Long id) {
        return enrollmentService.getEnrollmentById(id);
    }

    @GetMapping("/{id}/details")
    @Operation(summary = "Inscription + étudiant + cours (2 appels Feign)")
    public EnrollmentDetailsDTO getDetails(@PathVariable Long id) {
        return enrollmentService.getEnrollmentDetails(id);
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "Inscriptions d'un étudiant")
    public List<Enrollment> getByStudent(@PathVariable Long studentId) {
        return enrollmentService.getEnrollmentsByStudent(studentId);
    }

    @GetMapping("/course/{courseId}")
    @Operation(summary = "Inscriptions à un cours")
    public List<Enrollment> getByCourse(@PathVariable Long courseId) {
        return enrollmentService.getEnrollmentsByCourse(courseId);
    }

    // ------------------------- Actions métier -------------------------

    @PostMapping
    @Operation(summary = "Inscrire un étudiant à un cours (vérifie l'étudiant et le cours via Feign)")
    public ResponseEntity<Enrollment> enroll(@Valid @RequestBody EnrollmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(enrollmentService.enroll(request.studentId(), request.courseId()));
    }

    @PutMapping("/{id}/grade")
    @Operation(summary = "Attribuer une note (0-20) : >= 10 → COMPLETED, sinon FAILED")
    public Enrollment assignGrade(@PathVariable Long id, @Valid @RequestBody GradeRequest request) {
        return enrollmentService.assignGrade(id, request.grade());
    }

    @PutMapping("/{id}/drop")
    @Operation(summary = "Abandon du cours (uniquement depuis ACTIVE)")
    public Enrollment drop(@PathVariable Long id) {
        return enrollmentService.drop(id);
    }

    @PutMapping("/{id}/withdraw")
    @Operation(summary = "Retrait de l'inscription (uniquement depuis ACTIVE)")
    public Enrollment withdraw(@PathVariable Long id) {
        return enrollmentService.withdraw(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une inscription")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        enrollmentService.deleteEnrollment(id);
        return ResponseEntity.noContent().build();
    }
}
