# Présentation du projet — DS Architecture des composants (GL5)

**Sujet :** Mise en place d'une architecture microservices avec Spring Cloud : résilience, surveillance et CQRS
**Projet de départ :** le backend monolithique *Student Management* (projet DevOps CI/CD)
**Dépôt :** https://github.com/amine-boulila/MICROSERVICES_IGL5 · **Jira :** projet `KAN`

---

## 1. Le principe

Le monolithe (Student, Department, Course, Enrollment) est découpé en **4 microservices**, chacun avec
**sa propre base MySQL**, reliés par l'infrastructure Spring Cloud.

```
                 Frontend React (:5173)
                          │
                   API Gateway (:8080)  ── routage lb://, CORS
                          │
   ┌──────────────┬───────┴───────┬───────────────────┐
department(8081) student(8082)  course(8083)  enrollment(8084) ← CQRS + Axon
 department_db   student_db      course_db     enrollment_db + Axon Server

 Eureka (:8761) · Config Server (:8888) · Zipkin · Prometheus · Grafana
```

Les relations JPA entre services sont remplacées par des **identifiants** et des appels **OpenFeign**
(ex. student-service vérifie que le département existe auprès de department-service).

---

## 2. Correspondance avec l'énoncé

| Demandé dans l'énoncé | Réalisé | Où le voir |
|---|---|---|
| Config Server | Configuration centralisée, backend Git (`config-repo/`) | `config-server/`, `config-repo/` |
| Eureka Server | Annuaire, tous les services enregistrés | http://localhost:8761 |
| Microservices autonomes | 4 services, une base MySQL chacun (Docker) | `*-service/` |
| API Gateway | Point d'entrée unique `/api/**`, CORS | `api-gateway/` |
| Communication synchrone | OpenFeign (student → department, enrollment → student + course) | `clients/` |
| Swagger, Postman | Swagger UI sur chaque service | `:808x/swagger-ui.html` |
| Resilience4j (Retry 3×500 ms, Rate Limiter 5 req/s, Circuit Breaker) | Configuré dans `config-repo/enrollment-service.yml` | [demo-resilience.md](demo-resilience.md) |
| Méthode Fallback | Lecture → réponse dégradée ; écriture → 503 clair | `RemoteDataService.java` |
| 5 types de défaillances | Toutes démontrées (service arrêté, latence > 5 s, réponse corrompue, mauvaise URL, base inaccessible) | [demo-resilience.md](demo-resilience.md) |
| Équilibrage de charge | Spring Cloud LoadBalancer, 2 instances de course-service (répartition 5/5 mesurée) | [demo-load-balancing.md](demo-load-balancing.md) |
| Zipkin, Micrometer, Prometheus, Grafana | Traces distribuées, métriques, dashboard provisionné | [demo-observability.md](demo-observability.md) |
| CQRS + Axon + MySQL, Axon Server Docker | enrollment-service : commandes, événements, Aggregate, projection MySQL, `@QueryHandler`, replay | [demo-cqrs.md](demo-cqrs.md) |
| API REST commandes / requêtes | `/enrollments/commands` et `/enrollments/queries` | Swagger enrollment-service |

---

## 3. Correspondance avec la grille d'évaluation

| Critère (points) | Ce qui le justifie |
|---|---|
| **Travail effectué (9)** | Les 10 étapes de l'énoncé réalisées et testées (45 tests automatisés, démonstrations mesurées) |
| **Scénario (1)** | Scénario de démo prêt, voir § 4 |
| **Excellence (3)** | Frontend React (thème « registre », recherche, filtres, journal d'événements, réponse dégradée visible) · **SonarQube** sur department-service (Quality Gate OK : 0 bug, 0 vulnérabilité, 0 code smell, 91 % de couverture) · dashboard Grafana · fiches de démo · guide de démarrage |
| **Maîtrise du code et des concepts (5)** | Choix argumentés et limites mesurées (voir § 5) |
| **Git / Jira (2)** | Une branche par étape fusionnée en `--no-ff`, Conventional Commits · Jira : 11 epics, 45 tâches, clés `KAN-xx` dans les branches et commits récents |

---

## 4. Scénario de démonstration (≈ 10 min)

1. **Architecture** — Eureka (:8761) : tous les services `UP`.
2. **Frontend** (:5173) — inscrire un étudiant à un cours, le noter → tampon « Admis ».
3. **CQRS** — ouvrir le dossier : journal des événements lu dans l'event store ; filtrer par statut (requête CQRS côté serveur).
4. **Résilience** — arrêter course-service : le dossier affiche une **réponse dégradée** ; le circuit breaker passe OPEN puis se referme au redémarrage.
5. **Load balancing** — 2 instances de course-service : l'en-tête `X-Instance-Id` alterne 8083 / 8093.
6. **Observabilité** — Zipkin : une requête traverse 4 services ; Grafana : latence et état des circuits.
7. **Git / Jira** — historique `main` et tableau Jira.

Démarrage complet : [DEMARRAGE.md](DEMARRAGE.md).

---

## 5. Points techniques à retenir

- **Une base par service** : isolation logique (un serveur MySQL, 4 bases) ; pas de jointure entre services.
- **Fallback sur `@Retry`**, pas sur `@CircuitBreaker` (sinon aucune nouvelle tentative) ; bean séparé à cause des proxys AOP.
- **Lecture ≠ écriture** : on dégrade une lecture, jamais une écriture (pas d'inscription non vérifiée).
- **Circuit par service, pas par instance** : limite mesurée lors du crash d'une instance, assumée et documentée.
- **CQRS** : identifiant `student-X-course-Y` → l'unicité est garantie par l'event store ; la vue MySQL est reconstructible par **replay**.
- **Problèmes réels résolus** : conflit de versions Resilience4j / BOM Spring Cloud, sérialisation des listes via Axon Server, endpoints actuator désactivés par défaut.

---

## 6. Technologies

Java 21 · Spring Boot 3.5 · Spring Cloud 2025.0 (Eureka, Config, Gateway, OpenFeign, LoadBalancer) ·
Resilience4j · Micrometer · Zipkin · Prometheus · Grafana · Axon Framework 4.13 / Axon Server ·
MySQL 8.4 · Docker Compose · React 19 + Vite · Git / GitHub · Jira
