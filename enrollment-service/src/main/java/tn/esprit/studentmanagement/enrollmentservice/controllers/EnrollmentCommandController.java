package tn.esprit.studentmanagement.enrollmentservice.controllers;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentRequest;
import tn.esprit.studentmanagement.enrollmentservice.dto.GradeRequest;
import tn.esprit.studentmanagement.enrollmentservice.services.EnrollmentCommandService;

import java.util.Map;

/**
 * API des COMMANDES (écriture) : des INTENTIONS, qui ne renvoient pas l'état de la ressource
 * (la vue de lecture est mise à jour juste après : cohérence à terme). On renvoie l'identifiant
 * et la commande exécutée ; l'état se lit via /enrollments/queries.
 */
@RateLimiter(name = "enrollmentApi")
@RestController
@RequestMapping("/enrollments/commands")
@RequiredArgsConstructor
@Tag(name = "Enrollments – Commands", description = "Côté écriture (CQRS) : inscrire, noter, abandonner, retirer")
public class EnrollmentCommandController {

    private final EnrollmentCommandService commandService;

    @PostMapping
    @Operation(summary = "EnrollStudentCommand : inscrire un étudiant à un cours")
    public ResponseEntity<Map<String, String>> enroll(@Valid @RequestBody EnrollmentRequest request) {
        String id = commandService.enroll(request.studentId(), request.courseId());
        return ResponseEntity.status(HttpStatus.CREATED).body(accepted(id, "EnrollStudentCommand"));
    }

    @PutMapping("/{id}/grade")
    @Operation(summary = "AssignGradeCommand : note 0-20 (>= 10 → COMPLETED, sinon FAILED)")
    public Map<String, String> assignGrade(@PathVariable String id, @Valid @RequestBody GradeRequest request) {
        commandService.assignGrade(id, request.grade());
        return accepted(id, "AssignGradeCommand");
    }

    @PutMapping("/{id}/drop")
    @Operation(summary = "DropEnrollmentCommand : abandon (uniquement depuis ACTIVE)")
    public Map<String, String> drop(@PathVariable String id) {
        commandService.drop(id);
        return accepted(id, "DropEnrollmentCommand");
    }

    @PutMapping("/{id}/withdraw")
    @Operation(summary = "WithdrawEnrollmentCommand : retrait (uniquement depuis ACTIVE)")
    public Map<String, String> withdraw(@PathVariable String id) {
        commandService.withdraw(id);
        return accepted(id, "WithdrawEnrollmentCommand");
    }

    private static Map<String, String> accepted(String id, String command) {
        return Map.of("enrollmentId", id, "command", command, "result", "événement enregistré");
    }
}
