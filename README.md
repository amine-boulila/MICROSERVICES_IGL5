# Student Management — Architecture Microservices (Spring Cloud)

Projet du DS *Architecture des composants* (GL5) : migration du backend monolithique
`student-management` vers une architecture microservices avec Spring Cloud,
résilience, surveillance et CQRS.

## Architecture

```
                         ┌──────────────┐
         Client ───────▶ │ API Gateway  │
                         └──────┬───────┘
                                │ routage (lb://service-name)
      ┌───────────────┬─────────┴─────┬──────────────────┐
      ▼               ▼               ▼                  ▼
 department-     student-        course-          enrollment-
  service         service         service        service (CQRS)
      │               │               │                  │
 department_db    student_db      course_db       enrollment_db

 Infrastructure : config-server · eureka-server
 Observabilité  : Zipkin · Prometheus · Grafana
 CQRS           : Axon Server (Docker)
```

## Microservices

| Service              | Entité              | Base MySQL      | Rôle                                   |
|----------------------|---------------------|-----------------|----------------------------------------|
| department-service   | Department          | `department_db` | Gestion des départements               |
| student-service      | Student             | `student_db`    | Gestion des étudiants                  |
| course-service       | Course              | `course_db`     | Catalogue des cours                    |
| enrollment-service   | Enrollment, Status  | `enrollment_db` | Inscriptions, notes, statuts — **CQRS** |

Les relations JPA entre services sont remplacées par des identifiants
(`departmentId`, `studentId`, `courseId`) et des appels REST via OpenFeign.

## Démarrage

Guide complet (prérequis, compilation, commandes, vérifications, arrêt, problèmes fréquents) :
**[docs/DEMARRAGE.md](docs/DEMARRAGE.md)**

Ordre à respecter :

1. `docker compose up -d` — MySQL (une base par microservice), Zipkin, Prometheus, Grafana, Axon Server
2. `eureka-server` — http://localhost:8761
3. `config-server` — http://localhost:8888
4. les microservices (`mvn spring-boot:run` dans chaque dossier)
5. `api-gateway` — http://localhost:8080 (point d'entrée unique : `/api/...`)
6. `frontend` — `npm install` puis `npm run dev` dans `frontend/` → http://localhost:5173

## Étapes

- [x] 0. Initialisation du dépôt
- [x] 1. Eureka Server — `eureka-server/` (port 8761)
- [x] 2. Config Server — `config-server/` (port 8888), fichiers servis depuis `config-repo/`
- [x] 3. department-service — port 8081, base `department_db`, Swagger : `/swagger-ui.html`
- [x] 4. course-service & student-service (Feign)
  - [x] course-service — port 8083, base `course_db`, code de cours unique (409)
  - [x] student-service — port 8082, base `student_db`, Feign vers department-service
- [x] 5. API Gateway — port 8080, `/api/departments|students|courses/**`, routes : `/actuator/gateway/routes`
- [x] 6. enrollment-service — port 8084, base `enrollment_db`, Feign vers student + course, machine à états
- [x] 7. Résilience (Resilience4j : Retry, Rate Limiter, Circuit Breaker, Fallback) — démo : [`docs/demo-resilience.md`](docs/demo-resilience.md)
- [x] 8. Équilibrage de charge (Spring Cloud LoadBalancer) — 2 instances de course-service (8083, 8093), démo : [`docs/demo-load-balancing.md`](docs/demo-load-balancing.md)
- [x] 9. Observabilité (Zipkin, Micrometer, Prometheus, Grafana) — Zipkin :9411, Prometheus :9090, Grafana :3000, démo : [`docs/demo-observability.md`](docs/demo-observability.md)
- [x] 10. CQRS avec Axon sur enrollment-service — Axon Server :8024, `/enrollments/commands` et `/enrollments/queries`, démo : [`docs/demo-cqrs.md`](docs/demo-cqrs.md)

## Documents

Énoncé et grille d'évaluation : voir [`docs/`](docs/).

## Frontend

React + Vite (`frontend/`), thème « Registre universitaire » : papier, encre, statuts en tampons.
Il n'appelle que l'API Gateway. Écrans : étudiants, cours, départements, inscriptions CQRS
(commandes, dossier avec journal des événements, réponse dégradée visible quand un service tombe).
