package tn.esprit.studentmanagement.enrollmentservice.entities;

/**
 * Cycle de vie d'une inscription :
 *
 *                    ┌── note >= 10 ──▶ COMPLETED
 *   création ─▶ ACTIVE ── note <  10 ──▶ FAILED
 *                    ├── drop ────────▶ DROPPED
 *                    └── withdraw ────▶ WITHDRAWN
 *
 * Seul ACTIVE permet une transition ; les 4 autres statuts sont finaux.
 */
public enum Status {
    ACTIVE,
    COMPLETED,
    DROPPED,
    FAILED,
    WITHDRAWN
}
