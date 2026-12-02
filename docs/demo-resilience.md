# Démo — Résilience (Resilience4j)

Configuration : `config-repo/enrollment-service.yml` · Code : `enrollment-service/.../services/RemoteDataService.java`

Pré-requis : tous les services démarrés. Commandes PowerShell (`curl.exe`, pas l'alias `curl`).

## Observer

```powershell
curl.exe -s http://localhost:8084/actuator/circuitbreakers                     # état des circuits
curl.exe -s http://localhost:8084/actuator/circuitbreakerevents/courseService   # transitions, erreurs
curl.exe -s http://localhost:8084/actuator/retryevents/courseService            # tentatives et exceptions
curl.exe -s http://localhost:8080/api/enrollments/1/details                     # "partial": true = réponse dégradée
```

## Les 5 défaillances

| # | Défaillance | Déclencher | Rétablir |
|---|---|---|---|
| 1 | Disponibilité | arrêter course-service | le relancer |
| 2 | Temps de réponse > 5 s | `curl.exe -X POST "http://localhost:8083/chaos/latency?ms=6000"` | `curl.exe -X POST http://localhost:8083/chaos/reset` |
| 3 | Réponse incorrecte | `curl.exe -X POST "http://localhost:8083/chaos/corrupt?enabled=true"` | `curl.exe -X POST http://localhost:8083/chaos/reset` |
| 4 | URL mal configurée | relancer enrollment-service avec `--spring.cloud.openfeign.client.config.course-service.url=http://localhost:9999` | relancer sans l'option |
| 5 | Base de données inaccessible | `docker exec mysql mysql -uroot -proot -e "RENAME TABLE course_db.course TO course_db.course_hors_service;"` | `docker exec mysql mysql -uroot -proot -e "RENAME TABLE course_db.course_hors_service TO course_db.course;"` |

Pour chaque panne, appeler 2-3 fois :

```powershell
curl.exe -s http://localhost:8080/api/enrollments/1/details                     # lecture → 200 dégradé (partial=true)
curl.exe -s -X POST http://localhost:8080/api/enrollments -H "Content-Type: application/json" -d '{\"studentId\":2,\"courseId\":2}'   # écriture → 503
```

## Résultats attendus (mesurés)

| Défaillance | Comportement observé |
|---|---|
| 1. course-service arrêté | Req. 1 : 3 tentatives puis fallback · req. 2 : circuit **OPEN** · req. 3 : **97 ms, 0 appel** · relance : OPEN → HALF_OPEN → CLOSED |
| 2. latence 6 s | `Read timed out` après 5 s × 3 tentatives (~16 s) puis fallback |
| 3. données corrompues | `InvalidRemoteResponseException` → fallback ; **aucune inscription créée** |
| 4. URL :9999 | `Connection refused` → retry → circuit OPEN → réponse en ~190 ms |
| 5. table absente | course-service répond 500 → retry → fallback → circuit OPEN |
| Rate limiter | rafale de 8 requêtes : 5 × 200, 3 × 429 |

## Points clés pour l'oral

- **Fallback sur `@Retry`, pas sur `@CircuitBreaker`** : sinon l'exception serait absorbée avant le Retry (jamais de nouvelle tentative).
- **Bean séparé (`RemoteDataService`)** : les annotations passent par un proxy AOP, un appel interne (`this.x()`) l'ignorerait.
- **Lecture ≠ écriture** : lecture → réponse dégradée ; écriture → 503 (on n'invente jamais une vérification).
- **404 ≠ panne** : ni réessayé, ni compté par le circuit breaker (`ignore-exceptions`).
- **Un circuit par dépendance** : la panne de course-service n'ouvre pas le circuit de student-service.
- **Coût du retry** : sur des timeouts, il multiplie la latence (3 × 5 s). Le circuit breaker limite ce coût après quelques échecs.
- **Timeouts Feign obligatoires** : sans eux, un service muet bloque l'appel indéfiniment.
