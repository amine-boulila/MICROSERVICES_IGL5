package tn.esprit.studentmanagement.enrollmentservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.axonframework.config.EventProcessingConfiguration;
import org.axonframework.eventhandling.StreamingEventProcessor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.enrollmentservice.query.EnrollmentProjection;

import java.util.Map;

/**
 * REPLAY (démonstration de l'Event Sourcing) : reconstruit la vue enrollment_view
 * à partir de TOUS les événements de l'event store.
 *   1. arrêt du processeur  2. position remise au début (+ @ResetHandler qui vide la vue)  3. redémarrage
 * Endpoint d'ADMINISTRATION, réservé à la démo (à protéger ou retirer en production).
 */
@RestController
@RequestMapping("/enrollments/admin")
@RequiredArgsConstructor
@Tag(name = "Enrollments – Admin", description = "Rejeu des événements (reconstruction du modèle de lecture)")
public class ReplayController {

    private final EventProcessingConfiguration eventProcessingConfiguration;

    @PostMapping("/replay")
    @Operation(summary = "Vider enrollment_view et la reconstruire en rejouant tous les événements")
    public Map<String, String> replay() {
        StreamingEventProcessor processor = eventProcessingConfiguration
                .eventProcessor(EnrollmentProjection.PROCESSING_GROUP, StreamingEventProcessor.class)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Processeur " + EnrollmentProjection.PROCESSING_GROUP + " introuvable ou non rejouable"));
        processor.shutDown();
        processor.resetTokens(); // appelle @ResetHandler (vide la vue) puis repart du début du flux
        processor.start();
        return Map.of("processor", EnrollmentProjection.PROCESSING_GROUP,
                "result", "replay lancé : la vue est reconstruite à partir des événements");
    }
}
