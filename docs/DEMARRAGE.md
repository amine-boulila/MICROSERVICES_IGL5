# Guide de démarrage du projet

Ce guide explique comment lancer **tout le projet sur votre machine**, étape par étape, puis vérifier
que tout fonctionne. Les commandes sont pour **PowerShell** (Windows).

---

## 1. Prérequis

| Outil | Version testée | Vérifier |
|---|---|---|
| Node.js (frontend) | 22 | `node -v` |
| Java (JDK) | 21 | `java -version` |
| Maven | 3.9 | `mvn -v` |
| Docker Desktop | 29 | `docker --version` — **Docker Desktop doit être lancé** |
| Git | — | `git --version` |

Ports utilisés (ils doivent être libres) :

| Port | Composant | Port | Composant |
|---|---|---|---|
| 3306 | MySQL | 8080 | API Gateway |
| 9411 | Zipkin | 8081 | department-service |
| 9090 | Prometheus | 8082 | student-service |
| 3000 | Grafana | 8083 | course-service (8093 : 2e instance, optionnelle) |
| 8024 / 8124 | Axon Server | 8084 | enrollment-service |
| 8761 | Eureka | 8888 | Config Server |

---

## 2. Récupérer le projet (première fois)

```powershell
git clone https://github.com/amine-boulila/MICROSERVICES_IGL5.git
```
```powershell
cd MICROSERVICES_IGL5
```

> Le Config Server lit sa configuration dans le dossier `config-repo/` **sur GitHub, branche `main`**.
> Une modification locale de `config-repo/` n'est prise en compte qu'après un `git push` sur `main`.

---

## 3. Compiler tous les modules (première fois, ou après une modification du code)

```powershell
foreach ($m in "eureka-server","config-server","department-service","student-service","course-service","enrollment-service","api-gateway") { Push-Location $m; mvn -q package -DskipTests; Pop-Location }
```

Chaque module produit un jar dans son dossier `target/`. Pour lancer aussi les tests, retirer `-DskipTests`.

---

## 4. Démarrer l'infrastructure Docker

```powershell
docker compose up -d
```

Cela démarre **MySQL** (crée les 4 bases au premier lancement), **Zipkin**, **Prometheus**, **Grafana**
et **Axon Server**. Le premier lancement télécharge les images (plusieurs minutes).

Vérifier que les 5 conteneurs tournent :

```powershell
docker ps
```

---

## 5. Démarrer les applications — L'ORDRE EST IMPORTANT

Chaque application se lance dans **son propre terminal** et y reste ouverte.
Attendre la ligne `Started ...Application in X seconds` avant de lancer la suivante.

| # | Application | Pourquoi à ce moment-là |
|---|---|---|
| 1 | `eureka-server` | L'annuaire : tous les autres s'y enregistrent |
| 2 | `config-server` | Fournit la configuration (ports, bases...) à tous les services |
| 3 | `department-service`, `student-service`, `course-service` | Services métier (ordre libre entre eux) |
| 4 | `enrollment-service` | Appelle student et course ; a besoin d'Axon Server |
| 5 | `api-gateway` | Point d'entrée unique, route vers les services |
| 6 | `frontend` | Interface web (React + Vite), appelle uniquement la gateway |

**Dans chaque terminal**, depuis la racine du projet :

```powershell
cd eureka-server; mvn spring-boot:run
```
```powershell
cd config-server; mvn spring-boot:run
```
```powershell
cd department-service; mvn spring-boot:run
```
```powershell
cd student-service; mvn spring-boot:run
```
```powershell
cd course-service; mvn spring-boot:run
```
```powershell
cd enrollment-service; mvn spring-boot:run
```
```powershell
cd api-gateway; mvn spring-boot:run
```

Puis le frontend (Node.js 20+ requis) → http://localhost:5173 :

```powershell
cd frontend; npm install; npm run dev
```

> **Avec IntelliJ** : ouvrir chaque module et lancer la classe `...Application` (bouton ▶), dans le même ordre.

> **Pourquoi l'ordre ?** Si le Config Server n'est pas encore démarré, un service démarre quand même
> (`optional:configserver:`) mais **sans sa configuration** : mauvais port (8080), pas de base de données
> → il échoue ou entre en conflit avec la gateway. Il suffit alors de l'arrêter (Ctrl+C) et de le relancer.

### Option rapide : tout lancer en une commande

Ouvre une fenêtre PowerShell par application, dans l'ordre, avec une pause entre chaque :

```powershell
$apps = "eureka-server","config-server","department-service","student-service","course-service","enrollment-service","api-gateway"; foreach ($a in $apps) { Start-Process powershell -ArgumentList "-NoExit","-Command","cd '$PWD\$a'; mvn spring-boot:run"; Start-Sleep -Seconds 25 }
```

(Si une machine est lente, augmenter la pause : `-Seconds 40`.)

### Optionnel : 2e instance de course-service (démo d'équilibrage de charge)

```powershell
cd course-service; mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8093"
```

> Les guillemets autour de `-Dspring-boot.run.arguments=...` sont nécessaires en PowerShell.

---

## 6. Vérifier que tout fonctionne

### Les interfaces

| URL | Ce qu'on doit voir |
|---|---|
| http://localhost:8761 | **Eureka** : 6 applications `UP` (API-GATEWAY, CONFIG-SERVER, DEPARTMENT, STUDENT, COURSE, ENROLLMENT — Eureka ne s'affiche pas lui-même) |
| http://localhost:8080/actuator/gateway/routes | Les 4 routes de la gateway |
| http://localhost:8081/swagger-ui.html | Swagger de department-service (idem 8082, 8083, 8084) |
| http://localhost:9411 | **Zipkin** : traces des requêtes |
| http://localhost:9090/targets | **Prometheus** : toutes les cibles `UP` |
| http://localhost:3000 | **Grafana** (admin / admin) → dossier *Student Management* |
| http://localhost:8024 | **Axon Server** : événements d'enrollment-service |

> Après le démarrage, la gateway peut répondre **503** pendant ~10 s : elle n'a pas encore
> découvert le service dans Eureka. Attendre un peu et réessayer.

### Test rapide de bout en bout (via la gateway)

```powershell
curl.exe http://localhost:8080/api/departments
```
```powershell
curl.exe http://localhost:8080/api/courses
```
```powershell
curl.exe http://localhost:8080/api/students
```
```powershell
curl.exe http://localhost:8080/api/enrollments/queries
```

Inscrire un étudiant (CQRS) puis lire le résultat :

```powershell
curl.exe -X POST http://localhost:8080/api/enrollments/commands -H "Content-Type: application/json" -d '{\"studentId\":1,\"courseId\":2}'
```
```powershell
curl.exe http://localhost:8080/api/enrollments/queries/student-1-course-2/details
```

> Ces commandes supposent que l'étudiant 1 et le cours 2 existent. Sur une base vide,
> créer d'abord un département, un cours et un étudiant (Swagger ou Postman).

### Scénarios de démonstration

| Sujet | Fiche |
|---|---|
| Résilience (5 pannes, retry, circuit breaker, rate limiter) | [demo-resilience.md](demo-resilience.md) |
| Équilibrage de charge (2 instances) | [demo-load-balancing.md](demo-load-balancing.md) |
| Observabilité (Zipkin, Prometheus, Grafana) | [demo-observability.md](demo-observability.md) |
| CQRS + Event Sourcing (Axon) | [demo-cqrs.md](demo-cqrs.md) |
| Qualité du code (SonarQube) | [demo-sonarqube.md](demo-sonarqube.md) |

---

## 7. Arrêter le projet

1. Dans chaque terminal d'application : **Ctrl+C** (arrêt propre : le service se désenregistre d'Eureka).
2. Arrêter les conteneurs (les données sont conservées) :

```powershell
docker compose down
```

Pour **tout effacer** (bases MySQL et événements Axon compris) et repartir de zéro :

```powershell
docker compose down -v
```

---

## 8. Problèmes fréquents

| Symptôme | Cause / solution |
|---|---|
| `Port 8083 was already in use` | Une ancienne instance tourne encore. Trouver et arrêter le processus : `Get-NetTCPConnection -LocalPort 8083 -State Listen` puis `Stop-Process -Id <OwningProcess>` |
| Un service démarre sur le port **8080** au lieu du sien | Le Config Server n'était pas prêt (voir l'ordre, § 5). Relancer le service |
| `Communications link failure` (MySQL) | Docker Desktop ou le conteneur `mysql` n'est pas démarré : `docker compose up -d` |
| Gateway : **503** juste après le démarrage | Découverte Eureka en cours (~5-10 s). Réessayer |
| enrollment-service : `Connection refused ... 8124` | Axon Server pas encore prêt : attendre `docker ps` → `axon-server Up`, puis relancer |
| `mvn package` échoue : `Unable to rename ... .jar` | Le jar est verrouillé par l'application en cours (Windows). L'arrêter avant de recompiler |
| Modification de `config-repo/` sans effet | Le Config Server lit GitHub (`main`) : faire `git push`, puis redémarrer le service |
| Grafana n'affiche pas un dashboard modifié | `docker compose restart grafana` |
| Requête avec accents en 400 (`Invalid UTF-8`) | Problème d'encodage du terminal : utiliser Swagger ou Postman, ou un fichier JSON en UTF-8 |
