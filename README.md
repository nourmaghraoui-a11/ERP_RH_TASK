# ERP – Module RH

Module Ressources Humaines d'un ERP : recrutement, congés, paie, dossier employé,
intégration, formation, notes de frais. Les autres modules (comptabilité, gestion de
projet…) sont **simulés** dans le package `simulation`.

## Prérequis
- Java 17
- Maven 3.9+ (ou le wrapper `mvnw`)
- Docker (pour PostgreSQL) ou PostgreSQL installé en local

## Démarrer
```bash
docker compose up -d        # lance PostgreSQL
mvn spring-boot:run         # lance l'application
```
API documentée sur http://localhost:8080/swagger-ui.html

## Structure
```
com.erp.rh
 ├─ commun/        Employe, sécurité, exceptions partagées
 ├─ recrutement/   conges/   paie/   formation/
 ├─ dossier/       integration/      frais/
 └─ simulation/    faux modules (comptabilité, gestion de projet...)
```
Un dossier par processus : chaque personne travaille dans le sien.

## Travail en équipe (Git)
- `main` : code stable. `develop` : intégration. Pas de push direct sur les deux.
- Une branche par tâche, créée depuis `develop` : `feature/conges`, `feature/paie`...
- Pull Request relue par un autre membre avant fusion.
- Scripts SQL Flyway nommés avec la date : `V20261214__creation_employe.sql`.
- Ne jamais commiter de mot de passe : utiliser `application-local.properties`.
