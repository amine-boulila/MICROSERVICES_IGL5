package tn.esprit.studentmanagement.courseservice.chaos;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Interrupteurs de pannes simulées — DÉMO DE RÉSILIENCE UNIQUEMENT.
 * Actif seulement si chaos.enabled=true. Non routé par la gateway : appelé directement sur :8083.
 *
 *   POST /chaos/latency?ms=6000       → GET /courses/{id} répond après 6 s
 *   POST /chaos/corrupt?enabled=true  → GET /courses/{id} renvoie des données incohérentes
 *   POST /chaos/reset                 → retour à la normale
 *   GET  /chaos                       → état actuel
 */
@RestController
@RequestMapping("/chaos")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "chaos.enabled", havingValue = "true")
@Tag(name = "Chaos", description = "Pannes simulées pour la démo de résilience")
public class ChaosController {

    private final ChaosState chaos;

    @GetMapping
    @Operation(summary = "État des pannes simulées")
    public Map<String, Object> state() {
        return Map.of("latencyMs", chaos.getLatencyMs(), "corruptResponses", chaos.isCorruptResponses());
    }

    @PostMapping("/latency")
    @Operation(summary = "Injecter une latence (ms) sur GET /courses/{id}")
    public Map<String, Object> latency(@RequestParam long ms) {
        chaos.setLatencyMs(ms);
        return state();
    }

    @PostMapping("/corrupt")
    @Operation(summary = "Renvoyer des données corrompues sur GET /courses/{id}")
    public Map<String, Object> corrupt(@RequestParam boolean enabled) {
        chaos.setCorruptResponses(enabled);
        return state();
    }

    @PostMapping("/reset")
    @Operation(summary = "Désactiver toutes les pannes simulées")
    public Map<String, Object> reset() {
        chaos.reset();
        return state();
    }
}
