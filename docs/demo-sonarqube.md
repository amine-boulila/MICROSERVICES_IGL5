# Qualité du code — SonarQube (department-service)

SonarQube fait une **analyse statique** du code : bugs, vulnérabilités, code smells, duplication,
et lit la **couverture des tests** mesurée par JaCoCo. Appliqué ici à **department-service**.

## Où c'est dans le code

| Fichier | Rôle |
|---|---|
| `docker-compose.yml` → service `sonarqube` (conteneur `sm-sonarqube`, profil `quality`) | serveur SonarQube, port 9000 |
| `department-service/pom.xml` → propriétés `sonar.*` | adresse du serveur, clé du projet, rapport JaCoCo |
| `department-service/pom.xml` → plugin `jacoco-maven-plugin` | mesure la couverture pendant `mvn verify` |
| `department-service/pom.xml` → plugin `sonar-maven-plugin` | envoie l'analyse (`mvn sonar:sonar`) |

## Lancer l'analyse

```powershell
docker compose --profile quality up -d sonarqube
```

1. Ouvrir http://localhost:9000 (1re fois : `admin` / `admin`, puis changer le mot de passe).
2. *My Account → Security → Generate Token* (type **Global Analysis Token**), copier le jeton.
3. Lancer l'analyse :

```powershell
cd department-service; mvn verify sonar:sonar "-Dsonar.token=VOTRE_JETON"
```

4. Résultat : http://localhost:9000/dashboard?id=department-service

Arrêter SonarQube après la démo (≈ 2 Go de RAM) : `docker compose --profile quality stop sonarqube`

## Résultat et corrections

| | 1re analyse | Après corrections |
|---|---|---|
| Vulnérabilités | 2 (critiques) | **0** |
| Bugs / Code smells | 0 / 0 | **0 / 0** |
| Couverture | 25 % | **91 %** |
| Quality Gate | OK | **OK** |

- **Vulnérabilité (règle java:S4684)** : le contrôleur recevait directement l'entité JPA `Department`
  en POST/PUT. Un client pouvait alors remplir n'importe quel champ (*mass assignment*).
  Correction : un DTO `dto/DepartmentRequest` (record) ne contient que les champs autorisés.
- **Couverture** : ajout de `DepartmentControllerTests` (cycle CRUD complet via MockMvc, 400 et 404).
