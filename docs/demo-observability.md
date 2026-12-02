# Démo — Observabilité (Zipkin, Prometheus, Grafana)

| Outil | URL | Rôle |
|---|---|---|
| Zipkin | http://localhost:9411 | Traçage distribué : chemin et durée de chaque requête |
| Prometheus | http://localhost:9090 | Collecte (pull) des métriques toutes les 5 s · *Status → Targets* |
| Grafana | http://localhost:3000 | Dashboard « Student Management – Microservices » (admin / admin, ou anonyme) |

Démarrage : `docker compose up -d` (MySQL + Zipkin + Prometheus + Grafana), puis les services Spring.

## Ce qui est en place

- **Traçage** : Micrometer Tracing (Brave) + reporter Zipkin dans la gateway et les 4 services ;
  `feign-micrometer` propage le `traceId` dans les appels Feign. Échantillonnage 100 % (dev).
- **Métriques** : `micrometer-registry-prometheus` → `/actuator/prometheus` ; tag `application`,
  histogrammes de latence (p95). Les métriques Resilience4j sont exportées automatiquement.
- **Prometheus** découvre les instances **via Eureka** (`eureka_sd_configs`) : une nouvelle instance
  (ex. course-service:8093) devient une cible sans modifier la configuration.
- **Grafana** : source de données et dashboard **provisionnés** (aucun clic) depuis `docker/grafana/`.

## Démo pas à pas

1. **Cibles** : Prometheus → *Status → Targets* : 6 instances `UP` (gateway, department, student,
   enrollment, course ×2).
2. **Une trace** :
   ```powershell
   curl.exe -s http://localhost:8080/api/enrollments/1/details
   ```
   Zipkin → *Run query* (service `api-gateway`) → 7 spans sur 4 services :
   gateway (server + client) → enrollment → student-service et course-service.
3. **Corrélation des logs** : le `traceId` apparaît dans les logs, ex.
   `[enrollment-service] [6b10876e…-af426f21…] Appel course-service : cours 2`.
4. **Incident visible** : générer du trafic, puis injecter de la latence sur les 2 instances :
   ```powershell
   curl.exe -X POST "http://localhost:8083/chaos/latency?ms=6000"
   curl.exe -X POST "http://localhost:8093/chaos/latency?ms=6000"
   # ... observer ~45 s, puis :
   curl.exe -X POST http://localhost:8083/chaos/reset
   curl.exe -X POST http://localhost:8093/chaos/reset
   ```

## Résultats mesurés

| Observation | Résultat |
|---|---|
| Cibles Prometheus | 6/6 `up=1`, découvertes via Eureka |
| Trace normale `/details` | 7 spans, 4 services, un seul `traceId` |
| Équilibrage (panneau Grafana) | 0,95 req/s sur 8083, 0,91 req/s sur 8093 |
| Incident latence (Grafana) | p95 qui monte vers 5-10 s ; circuit `courseService` CLOSED → OPEN/HALF_OPEN → CLOSED ; `studentService` reste CLOSED |
| Trace pendant l'incident (Zipkin) | 11,1 s : **2 tentatives** vers course-service (+30 ms et +5 574 ms = timeout 5 s + pause 500 ms), pas de 3e (circuit ouvert), puis fallback |

## Points clés pour l'oral

- **3 piliers** : logs (que s'est-il passé ici ?), traces (quel chemin, combien de temps ?), métriques (comment va le système dans le temps ?).
- **Spring Cloud Sleuth n'existe plus** depuis Spring Boot 3 : remplacé par **Micrometer Tracing**.
- **Trace / span / propagation** : un `traceId` commun, un `spanId` par étape, transmis dans l'en-tête HTTP `traceparent` (W3C).
- **Micrometer = SLF4J des métriques** : une façade, plusieurs registres (Prometheus ici).
- **Pull vs push** : Prometheus va chercher les métriques ; une cible muette est immédiatement visible (`up = 0`).
- **p95 plutôt que moyenne** : la moyenne masque les requêtes lentes.
- **Travail gaspillé** (vu dans la trace) : course-service a travaillé 6 s alors qu'enrollment avait abandonné à 5 s.

## Limites constatées

- Côté enrollment-service, le span **client** d'un appel Feign interrompu par timeout est incomplet
  (sans nom, 0 ms) ; les spans **serveur** de course-service, eux, montrent bien les tentatives.
- Grafana 12 ne recharge pas à chaud le dashboard modifié : redémarrer le conteneur
  (`docker compose restart grafana`) après modification du JSON.
- Zipkin stocke les traces **en mémoire** : elles sont perdues au redémarrage du conteneur (suffisant en dev).
