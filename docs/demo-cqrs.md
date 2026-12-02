# Démo — CQRS et Event Sourcing avec Axon (enrollment-service)

| Composant | Où | Rôle |
|---|---|---|
| Axon Server | http://localhost:8024 (UI), 8124 (gRPC) | **Event store** (source de vérité) + routage commandes / événements / requêtes |
| `enrollment_view` | MySQL `enrollment_db` | **Modèle de lecture** (projection), reconstructible |
| `token_entry` | MySQL `enrollment_db` | Position du processeur `enrollment-projection` dans le flux d'événements |

## Architecture

```
POST/PUT /enrollments/commands ─▶ EnrollmentCommandService ─▶ CommandGateway ─▶ EnrollmentAggregate
   (vérifie étudiant/cours via Feign                                          @CommandHandler : règles
    + Resilience4j AVANT d'envoyer)                                           apply(événement)
                                                                                     │
                                                                      Axon Server (event store)
                                                                                     │ événements
GET /enrollments/queries ─▶ EnrollmentQueryService ─▶ QueryGateway ─▶ EnrollmentProjection
                                                                      @QueryHandler ◀─ enrollment_view ◀─ @EventHandler
```

| Commandes | Événements |
|---|---|
| `EnrollStudentCommand` | `EnrollmentCreatedEvent` (ACTIVE) |
| `AssignGradeCommand` | `GradeAssignedEvent` (COMPLETED si ≥ 10, sinon FAILED) |
| `DropEnrollmentCommand` | `EnrollmentDroppedEvent` |
| `WithdrawEnrollmentCommand` | `EnrollmentWithdrawnEvent` |

## API (via la gateway, `http://localhost:8080/api`)

```powershell
# COMMANDES (écriture)
curl.exe -X POST http://localhost:8080/api/enrollments/commands -H "Content-Type: application/json" -d '{\"studentId\":1,\"courseId\":2}'
curl.exe -X PUT  http://localhost:8080/api/enrollments/commands/student-1-course-2/grade -H "Content-Type: application/json" -d '{\"grade\":14.5}'
curl.exe -X PUT  http://localhost:8080/api/enrollments/commands/student-1-course-1/withdraw
curl.exe -X PUT  http://localhost:8080/api/enrollments/commands/student-1-course-1/drop

# REQUÊTES (lecture)
curl.exe http://localhost:8080/api/enrollments/queries                      # toutes (?status=COMPLETED)
curl.exe http://localhost:8080/api/enrollments/queries/student-1-course-2
curl.exe http://localhost:8080/api/enrollments/queries/student/1
curl.exe http://localhost:8080/api/enrollments/queries/course/2
curl.exe http://localhost:8080/api/enrollments/queries/student-1-course-2/details   # + Feign
curl.exe http://localhost:8080/api/enrollments/queries/student-1-course-2/events    # historique (event store)

# REPLAY : reconstruit enrollment_view à partir de tous les événements
curl.exe -X POST http://localhost:8080/api/enrollments/admin/replay
```

## Résultats mesurés (scénario de bout en bout via la gateway)

| # | Action | Résultat |
|---|---|---|
| 1 | Inscrire 1 → cours 2 | **201** `student-1-course-2` |
| 2 | Lire la vue juste après | **200** ACTIVE (vue à jour en ~157 ms, aucune lecture 404) |
| 3 | Même inscription | **409** « déjà inscrit » |
| 4 | Étudiant 999 | **400** (vérifié via Feign avant la commande) |
| 6-7 | Notes 14,5 et 8 | COMPLETED / FAILED |
| 8 | Withdraw puis noter | **409** `INVALID_STATUS_TRANSITION` |
| 9 | Noter deux fois | **409** `INVALID_STATUS_TRANSITION` |
| 10 | Note 25 | **400** |
| 11 | Commande sur une inscription inexistante | **404** |
| 14 | Historique | `EnrollmentCreatedEvent` (seq 0) → `GradeAssignedEvent` (seq 1) |
| 15 | Détails | vue + étudiant + cours, `partial: false` |

### Event Sourcing en action

1. **Perte du modèle de lecture** : `DELETE FROM enrollment_view` → `GET /queries` renvoie `[]`.
2. **Unicité garantie par l'event store** : ré-inscrire 1 → 2 (la vue vide ne bloque plus) → **409**,
   Axon Server refuse : `[AXONIQ-2000] Invalid sequence number 0 for aggregate student-1-course-2, expected 2`.
3. **Replay** : `POST /admin/replay` → `@ResetHandler` vide la vue, les 6 événements sont rejoués
   dans l'ordre → vue **identique** à l'originale.

## Points clés pour l'oral

- **CQRS ≠ Event Sourcing** : CQRS sépare écriture et lecture ; l'Event Sourcing stocke les événements
  plutôt que l'état. Axon fait les deux.
- **Commande = intention** (impératif), **événement = fait** (passé, immuable).
- **`@CommandHandler` décide, `@EventSourcingHandler` applique** (aucune règle dans ce dernier : il sert aussi au rejeu).
- **Aggregate pur** : les appels Feign (étudiant/cours existent ?) sont faits AVANT la commande ;
  Resilience4j (étape 7) fonctionne toujours.
- **Identifiant déterministe** `student-X-course-Y` : l'unicité est garantie par l'event store,
  sans table ni contrainte SQL (problème classique de la « validation ensembliste » en CQRS).
- **Erreurs** : seule une `CommandExecutionException` avec un code dans `details` traverse Axon Server
  de façon exploitable → traduite en 400 / 409.
- **Cohérence à terme** : la vue est mise à jour après l'enregistrement de l'événement.
- **Replay** : le modèle de lecture est jetable ; on peut en créer de nouveaux à partir de l'historique.

## Problèmes rencontrés

- **Requêtes « liste » en 500 via Axon Server** (`ArrayList is not convertible to a List of EnrollmentView`) :
  les réponses sont sérialisées en JSON et une `List<EnrollmentView>` perd le type de ses éléments.
  Corrigé avec l'enveloppe typée `EnrollmentViews(List<EnrollmentView> items)`. Les tests ne l'avaient
  pas détecté : ils tournent sans Axon Server (bus local, aucune sérialisation).
- L'ancienne table CRUD `enrollment` reste en base (non supprimée) ; l'event store démarre vide :
  les inscriptions de l'étape 6 ne sont pas migrées.
