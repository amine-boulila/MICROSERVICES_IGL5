package tn.esprit.studentmanagement.courseservice.chaos;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * État des pannes simulées (CHAOS ENGINEERING), pour démontrer la résilience des appelants.
 * N'existe que si chaos.enabled=true (activé via le Config Server, jamais par défaut).
 * Atomic* : modifié par une requête HTTP, lu par d'autres en parallèle (thread-safe).
 */
@Component
@ConditionalOnProperty(name = "chaos.enabled", havingValue = "true")
public class ChaosState {

    private final AtomicLong latencyMs = new AtomicLong(0);
    private final AtomicBoolean corruptResponses = new AtomicBoolean(false);

    public long getLatencyMs() {
        return latencyMs.get();
    }

    public void setLatencyMs(long ms) {
        latencyMs.set(Math.max(0, ms));
    }

    public boolean isCorruptResponses() {
        return corruptResponses.get();
    }

    public void setCorruptResponses(boolean enabled) {
        corruptResponses.set(enabled);
    }

    public void reset() {
        latencyMs.set(0);
        corruptResponses.set(false);
    }
}
