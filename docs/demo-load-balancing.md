# Démo — Équilibrage de charge (Spring Cloud LoadBalancer)

Équilibrage **côté client** : l'appelant choisit l'instance à partir de l'annuaire Eureka.
- Feign : `@FeignClient(name = "course-service")` → Spring Cloud LoadBalancer
- Gateway : `uri: lb://course-service` → Spring Cloud LoadBalancer
- Algorithme : **round-robin** (par défaut). Bonus : `RandomLoadBalancer` pour course-service avec
  `--app.loadbalancer.course-service.random=true` (voir `enrollment-service/.../config/`).

Ribbon (proposé par l'énoncé) est en maintenance depuis 2018 et retiré de Spring Cloud depuis 2020 :
on utilise **OpenFeign + Spring Cloud LoadBalancer**, son remplaçant officiel.

## Lancer 2 instances de course-service

```powershell
cd course-service
java -jar target/course-service-0.0.1-SNAPSHOT.jar                     # instance 1 : port 8083 (Config Server)
java -jar target/course-service-0.0.1-SNAPSHOT.jar --server.port=8093  # instance 2 : l'argument de ligne de commande l'emporte
```

Même jar, même base `course_db` : les instances sont **sans état** (tout est en base), n'importe laquelle peut répondre.
Eureka affiche `COURSE-SERVICE (2)` : `localhost:course-service:8083` et `localhost:course-service:8093`.

## Observer la répartition

```powershell
# Via la gateway : l'en-tête X-Instance-Id alterne 8083 / 8093
1..6 | % { (curl.exe -s -D - -o NUL http://localhost:8080/api/courses | Select-String "X-Instance-Id").Line }

# Via Feign : nombre de requêtes reçues par chaque instance
curl.exe -s "http://localhost:8083/actuator/metrics/http.server.requests?tag=uri:/courses/%7Bid%7D"
curl.exe -s "http://localhost:8093/actuator/metrics/http.server.requests?tag=uri:/courses/%7Bid%7D"
```

## Résultats mesurés

| Test | Résultat |
|---|---|
| Gateway, 6 × `GET /api/courses` | 8083, 8093, 8083, 8093, 8083, 8093 |
| Feign, 10 × `/api/enrollments/1/details` | **5 requêtes sur 8083, 5 sur 8093** |
| Arrêt **propre** de 8093 (`/actuator/shutdown`) | Désenregistrement immédiat (`Unregistering ... DOWN`) · **10/10 réponses complètes** · 4 retries absorbent le délai des caches clients |
| **Crash** de 8093 (kill forcé) | 12 appels : **3 complets, 9 dégradés** · circuit `courseService` **OPEN** (50 % d'échecs) · retour à la normale en ~20-25 s |

L'arrêt propre nécessite l'endpoint `shutdown`, activé **uniquement en ligne de commande** pour la démo
(jamais dans la config partagée) :
`--management.endpoint.shutdown.access=unrestricted --management.endpoints.web.exposure.include=health,info,metrics,shutdown`

## Analyse : pourquoi le crash d'UNE instance ouvre le circuit

Le LoadBalancer raisonne par **instance**, le circuit breaker par **service** :

```
CircuitBreaker "courseService"   ← compte les échecs de "course-service" dans son ensemble
   └─ Feign → LoadBalancer       ← choisit 8083, 8093, 8083, 8093...
```

| Temps | Ce qui se passe |
|---|---|
| t = 0 | 8093 est tuée sans prévenir Eureka (contrairement à l'arrêt propre) |
| 0 → ~15 s | Eureka et les caches clients la listent encore : 1 appel sur 2 part vers l'instance morte |
| quelques appels | 50 % d'échecs = seuil atteint → circuit **OPEN** |
| circuit OPEN | **Tous** les appels sont refusés, même ceux qui auraient atteint 8083 (saine) → réponses dégradées |
| ~15 → ~25 s | Bail expiré, 8093 retirée d'Eureka → HALF_OPEN → appels de test vers 8083 OK → **CLOSED** |

Le système **se répare seul**. Ce n'est pas un bogue : c'est le compromis d'un circuit breaker par service.

### Amélioration possible (non retenue)

Activer le **retry du LoadBalancer sur l'instance suivante** (`spring-retry` +
`spring.cloud.loadbalancer.retry.max-retries-on-next-service-instance: 1`) : l'échec sur 8093 serait
absorbé à l'intérieur de l'appel, le circuit ne s'ouvrirait que si **toutes** les instances échouent.

Non retenue car :
- **deux couches de retry** se multiplient : 3 (Resilience4j) × 2 (LoadBalancer) = jusqu'à 6 appels par requête ;
- sur la panne de latence (timeout 5 s), le pire cas passerait de ~16 s à ~30 s ;
- gain limité à un seul scénario (crash avec plusieurs instances).

En production, on préfère une **détection plus rapide** des instances mortes (health checks,
orchestrateur type Kubernetes) plutôt qu'empiler les retries.

## Réglages DEV (config-repo/application.yml et eureka-server)

| Réglage | Défaut | Dev | Effet |
|---|---|---|---|
| `lease-renewal-interval-in-seconds` | 30 | 5 | heartbeat plus fréquent |
| `lease-expiration-duration-in-seconds` | 90 | 15 | instance morte détectée plus vite |
| `registry-fetch-interval-seconds` | 30 | 5 | copie locale de l'annuaire plus fraîche |
| `spring.cloud.loadbalancer.cache.ttl` | 35 s | 5 s | liste d'instances du LoadBalancer plus fraîche |
| `response-cache-update-interval-ms` (serveur) | 30000 | 5000 | Eureka sert un annuaire plus frais |

En production : valeurs par défaut (moins de trafic réseau sur de grandes flottes).

## Points clés pour l'oral

- **Côté client vs côté serveur** : pas de saut réseau ni de point central, mais chaque client porte la logique.
- **Instances sans état** : condition indispensable pour multiplier les instances.
- **Arrêt propre vs crash** : l'arrêt propre se désenregistre ; un crash n'est détecté qu'à l'expiration du bail.
- **Équilibrage + retry** : le retry de Resilience4j a absorbé l'arrêt propre (round-robin → autre instance).
- **Circuit par service, pas par instance** : limite mesurée et assumée (voir l'analyse ci-dessus).
