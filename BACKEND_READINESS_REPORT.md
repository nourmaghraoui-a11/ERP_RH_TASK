# BACKEND READINESS REPORT — ERP RH (PeopleFlow)

## 1. Architecture finale
- **Stack** : Spring Boot 3.5.0, Java 17 (compilé et testé sous JDK 21 avec `--release 17`), Spring Data JPA, Flyway, PostgreSQL, Spring Security (JWT stateless), Springdoc OpenAPI (`springdoc-openapi-starter-webmvc-ui:2.8.8`).
- **Structure modulaire (`com.erp.rh`)** :
  - `commun/` : `employe`, `security` (JWT, `CurrentUserService`, `AccessControlService`), `config` (`SecurityConfig`, `OpenApiConfig`), `exception` (`GlobalExceptionHandler`).
  - `recrutement/` : offres d'emploi, candidats, candidatures, entretiens, embauche atomique.
  - `integration/` : parcours d'intégration, tâches obligatoires/optionnelles, évaluation de période d'essai.
  - `dossier/` : dossiers employés, documents, workflow de demandes de modification avec justificatifs.
  - `conges/` : demandes de congés, chevauchements, verrouillage pessimiste, solde par année civile.
  - `formation/` : catalogue, demandes employé, validation manager, inscription RH avec contrôle budgétaire.
  - `frais/` : notes de frais, lignes plafonnées, validation manager, validation comptabilité, remboursement en paie.
  - `paie/` : profils salariaux, calcul CNSS/IRPP/CSS en `BigDecimal`, bulletins, cycle `BROUILLON -> A_CORRIGER -> BROUILLON -> VALIDE -> PAYE`.
  - `simulation/` : interfaces `ComptabiliteClient`, `BanqueClient`, `GestionProjetClient` et implémentations simulées avec journalisation `journal_echange` (`REQUIRES_NEW`) et budget formation persistant.
  - `dashboard/` : statistiques RH globales.

## 2. Sécurité & CORS
- **JWT stateless** (`SessionCreationPolicy.STATELESS`), secret configuré via `JWT_SECRET` (`erp.security.jwt.secret`), expiration via `JWT_EXPIRATION_MS` (défaut `3600000` ms).
- **Hachage** : `BCryptPasswordEncoder` (`mot_de_passe_hash` en base, exclu des DTO et annoté `@JsonIgnore`).
- **Réponses d'erreur** : `401 Unauthorized` (`{"erreur":"Authentification requise"}`) et `403 Forbidden` (`{"erreur":"Accès refusé"}`).
- **RBAC & Cloisonnement** (`@EnableMethodSecurity`, `@PreAuthorize`, `AccessControlService`) :
  - `EMPLOYE` : accès restreint à ses propres données (congés, dossier, demandes de modification, formations, notes de frais, bulletins/profil paie).
  - `MANAGER` : périmètre restreint aux subordonnés directs (`managerId == currentUser.id`) pour approbation congés/frais/formations, évaluation période d'essai et lecture dossiers/demandes.
  - `RH` : gestion employés, dossiers, demandes de modification, publication offres, embauche, catalogue/inscriptions formations, génération/correction paie.
  - `DIRECTION` : approbation/rejet offres de recrutement, supervision globale.
  - `COMPTABILITE` : validation/rejet comptable des notes de frais, renvoi à corriger / validation / paiement des bulletins de paie, configuration du budget formation.
- **CORS** : configuré via `erp.security.cors.allowed-origins` (`CORS_ALLOWED_ORIGINS`, défaut `http://localhost:5173`), méthodes `GET, POST, PUT, PATCH, DELETE, OPTIONS`, en-têtes `Authorization, Content-Type`.

## 3. DTO de réponse (aucune entité JPA exposée)
Vérifié automatiquement par `ControllerDtoAuditTest` :
- `EmployeResponse`, `AuthUserResponse`, `LoginResponse`
- `BulletinPaieResponse`, `ProfilSalarialResponse`, `LotPaieResponse`, `SynthesePaieResponse`
- `DemandeCongeResponse`, `SoldeCongeResponse`
- `DossierEmployeResponse`, `DocumentEmployeResponse`, `DemandeModificationDossierResponse`, `JustificatifModificationDossierResponse`, `DemandeModificationResponse`
- `FormationResponse`, `InscriptionFormationResponse`
- `NoteFraisResumeResponse`, `LigneFraisResponse`, `NoteFraisResponse`
- `ParcoursIntegrationResponse`, `TacheIntegrationResponse`, `ProgressionIntegrationResponse`
- `OffreEmploiResponse`, `CandidatResponse`, `CandidatureResponse`, `EntretienResponse`, `EmbaucheResponse`
- `JournalEchangeResponse`, `BudgetFormationResponse`, `DashboardResponse`

## 4. Migrations Flyway (`src/main/resources/db/migration/`)
16 migrations ordonnées sans doublon de version :
- `V20261215__creation_demande_conge.sql`
- `V20261216__creation_dossier_employe.sql`
- `V20261217__creation_formation.sql`
- `V20261218__creation_employe.sql`
- `V20261219__creation_recrutement.sql`
- `V20261220__creation_integration.sql`
- `V20261221__creation_simulation.sql`
- `V20261222__creation_frais.sql`
- `V20261223__creation_paie.sql`
- `V20261224__ajout_mot_de_passe_employe.sql`
- `V20261225__workflow_recrutement_approbation.sql`
- `V20261226__workflow_integration_essai.sql`
- `V20261227__workflow_modification_dossier.sql`
- `V20261228__workflow_formation_budget.sql`
- `V20261229__workflow_paie_correction.sql`
- `V20261230__contraintes_cles_etrangeres_employe.sql` (contrôle d'orphelins + FK `ON DELETE RESTRICT`)

## 5. Tests et limites connues
- **`mvn clean verify`** : **SUCCÈS** (`179` fichiers source compilés, `20` fichiers de test, **109 tests passés, 0 échec, 0 erreur**).
- **Limite critique (PostgreSQL / Docker indisponible dans l'environnement)** :
  - Le daemon Docker et PostgreSQL n'étaient pas disponibles pendant l'exécution ; les migrations `V20261215` à `V20261230`, `spring.jpa.hibernate.ddl-auto=validate`, le démarrage complet de `ErpRhApplication` contre PostgreSQL et les verrous `PESSIMISTIC_WRITE` en base réelle **n'ont pas encore été exécutés**.

## 6. Instructions de démarrage et configuration pour React (PeopleFlow)
```bash
docker compose up -d
export JWT_SECRET="remplacer-par-une-cle-secrete-d-au-moins-32-caracteres"
export CORS_ALLOWED_ORIGINS="http://localhost:5173"
mvn spring-boot:run
```
- Swagger UI : `http://localhost:8080/swagger-ui.html`
- Base API pour Axios : `http://localhost:8080`
- Authentification : `POST /api/auth/login` -> stocker le JWT et envoyer `Authorization: Bearer <token>`. Sur HTTP `401`, purger la session côté React et rediriger vers `/login`.
