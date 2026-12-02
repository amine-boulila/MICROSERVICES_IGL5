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

## Étapes

- [x] 0. Initialisation du dépôt
- [x] 1. Eureka Server — `eureka-server/` (port 8761)
- [x] 2. Config Server — `config-server/` (port 8888), fichiers servis depuis `config-repo/`
- [ ] 3. department-service
- [ ] 4. course-service & student-service (Feign)
- [ ] 5. API Gateway
- [ ] 6. enrollment-service
- [ ] 7. Résilience (Resilience4j : Retry, Rate Limiter, Circuit Breaker, Fallback)
- [ ] 8. Équilibrage de charge (Spring Cloud LoadBalancer)
- [ ] 9. Observabilité (Zipkin, Micrometer, Prometheus, Grafana)
- [ ] 10. CQRS avec Axon sur enrollment-service

## Documents

Énoncé et grille d'évaluation : voir [`docs/`](docs/).
