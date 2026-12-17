# Documentation – Personne 3 : Paie, Notes de frais, Modules simulés

Ce document décrit les packages `paie`, `frais` et `simulation` : rôle, règles métier, API, modèle de données,
intégration avec les autres processus et limites connues.

## Sommaire
1. [Vue d'ensemble](#1-vue-densemble)
2. [Notes de frais](#2-notes-de-frais)
3. [Paie](#3-paie)
4. [Modules simulés et journal des échanges](#4-modules-simulés-et-journal-des-échanges)
5. [Modèle de données](#5-modèle-de-données)
6. [Configuration](#6-configuration)
7. [Tests](#7-tests)
8. [Scénario complet (exemples curl)](#8-scénario-complet-exemples-curl)
9. [Limites connues et pistes d'amélioration](#9-limites-connues-et-pistes-damélioration)

---

## 1. Vue d'ensemble

| Package | Rôle |
|---|---|
| `com.erp.rh.frais` | Saisie, validation et remboursement des notes de frais |
| `com.erp.rh.paie` | Profils salariaux, calcul et cycle de vie des bulletins de paie |
| `com.erp.rh.simulation` | Faux modules (comptabilité, gestion de projet, banque) + journal des échanges |

### Dépendances entre packages

```mermaid
flowchart LR
    paie --> frais
    paie --> conges["conges (Personne 2)"]
    paie --> simulation
    frais --> simulation
    paie --> commun["commun (Employé)"]
    frais --> commun
```

- `paie` lit les **congés sans solde approuvés** (`DemandeCongeRepository`) pour calculer les retenues.
- `paie` appelle `FraisService` pour **ajouter les remboursements** de notes de frais au net à payer.
- `paie` et `frais` n'appellent jamais directement un module externe : tout passe par `simulation`.
  Quand un vrai module existera, seule la classe simulée correspondante sera à remplacer.
- Les identifiants d'employé sont des `Long` simples (convention du projet, pas de `@ManyToOne`).
- Les erreurs utilisent les exceptions communes : `BusinessException` (400), `ConflictException` (409),
  `ResourceNotFoundException` (404), toutes gérées par `GlobalExceptionHandler`.

---

## 2. Notes de frais

### Cycle de vie

```mermaid
stateDiagram-v2
    [*] --> BROUILLON
    BROUILLON --> SOUMISE: soumettre (>= 1 ligne)
    BROUILLON --> ANNULEE: annuler
    SOUMISE --> APPROUVEE: approuver (manager / RH / direction)
    SOUMISE --> REFUSEE: refuser (manager / RH / direction)
    SOUMISE --> ANNULEE: annuler
    APPROUVEE --> VALIDEE: valider-comptabilite
    APPROUVEE --> REFUSEE: refuser (comptabilité / direction)
    VALIDEE --> REMBOURSEE: bulletin de paie PAYE
```

### Règles métier

- Les lignes ne peuvent être ajoutées ou supprimées que sur une note en **BROUILLON**.
- **Plafonds par ligne** (TND) : `RESTAURATION` 80, `HEBERGEMENT` 250 ; pas de plafond pour `TRANSPORT`,
  `FOURNITURES`, `TELECOM`, `AUTRE`. Ils sont définis dans l'enum `CategorieFrais`.
- Un **code projet** (optionnel) est vérifié auprès du module projet simulé : inconnu ou clôturé → refus.
- **Qui décide ?** (le `decideurId` est fourni dans le corps de la requête)
  - Approuver / refuser une note SOUMISE : le **manager direct** de l'employé, ou un employé de rôle `RH` ou `DIRECTION`.
  - Valider / refuser une note APPROUVEE : rôle `COMPTABILITE` ou `DIRECTION`.
  - **Personne ne peut traiter sa propre note.**
- Un **refus exige un motif** (`commentaire` non vide).
- À la validation comptable : les coûts sont imputés aux projets des lignes, l'écriture est envoyée à la
  comptabilité simulée, et la référence (`ECR-XXXXXXXX`) est stockée sur la note.
- Le montant total est recalculé à chaque ajout/suppression de ligne (précision : 3 décimales, TND).

### Lien avec la paie

Une note `VALIDEE` est **réservée** par le prochain bulletin généré pour l'employé (`bulletin_paie_id` renseigné).
Elle passe `REMBOURSEE` quand ce bulletin est payé ; si le bulletin brouillon est supprimé, la note est libérée.

### API – `/api/frais`

| Méthode | Chemin | Description |
|---|---|---|
| POST | `/api/frais` | Créer une note `{employeId, titre}` (201) |
| GET | `/api/frais?employeId=&statut=` | Lister (filtres optionnels) |
| GET | `/api/frais/{id}` | Détail : `{note, lignes[]}` |
| POST | `/api/frais/{id}/lignes` | Ajouter une ligne (201) |
| DELETE | `/api/frais/{id}/lignes/{ligneId}` | Supprimer une ligne |
| PUT | `/api/frais/{id}/soumettre` | BROUILLON → SOUMISE |
| PUT | `/api/frais/{id}/approuver` | `{decideurId, commentaire?}` |
| PUT | `/api/frais/{id}/refuser` | `{decideurId, commentaire}` (motif obligatoire) |
| PUT | `/api/frais/{id}/valider-comptabilite` | `{decideurId, commentaire?}` |
| PUT | `/api/frais/{id}/annuler` | Annulation (BROUILLON ou SOUMISE) |

Corps d'une ligne : `{dateDepense (passée ou du jour), categorie, description, montant (> 0, 3 décimales max), codeProjet?, justificatif?}`.

---

## 3. Paie

### Cycle de vie d'un bulletin

```mermaid
stateDiagram-v2
    [*] --> BROUILLON: générer
    BROUILLON --> [*]: supprimer (pour régénérer)
    BROUILLON --> VALIDE: valider (écriture comptable)
    VALIDE --> PAYE: payer (ordre de virement)
```

Un bulletin `VALIDE` ou `PAYE` ne peut plus être supprimé.

### Profil salarial

Le dossier employé ne contient pas de salaire : `profil_salarial` le complète (1 profil par employé,
`PUT` = création ou mise à jour) : salaire brut de base, primes fixes, chef de famille, nombre d'enfants.

### Génération

- **Un employé** : `POST /api/paie/bulletins` `{employeId, annee, mois, primeExceptionnelle?}`.
- **Tous** : `POST /api/paie/bulletins/lot` `{annee, mois}` → pour chaque employé `ACTIF` ou `EN_INTEGRATION`.
  La réponse indique le nombre de bulletins créés et la liste des employés ignorés avec la raison
  (pas de profil salarial, déjà généré, pas encore embauché). Relancer un lot est sans danger (pas de doublon).
- Refus si : mois futur, employé `INACTIF`, employé pas encore embauché ce mois-là, aucun profil salarial,
  ou bulletin déjà existant (unicité employé + année + mois → 409).

### Formules de calcul (`CalculPaieService`)

Montants en TND, arrondis au millime (3 décimales, `HALF_UP`).

```
retenueAbsence = salaireBase × joursSansSolde / 30
brut           = salaireBase + primesFixes + primeExceptionnelle − retenueAbsence      (min 0)

cnssSalarie    = brut × 9,18 %
chargesPatron. = brut × 16,57 %

netAnnuel      = (brut − cnssSalarie) × 12
fraisPro       = min(10 % × netAnnuel ; 2000)
deductions     = fraisPro + 300 (chef de famille) + 100 × min(enfants ; 4)
revenuImposable= max(0 ; netAnnuel − deductions)

irpp (mensuel) = barème(revenuImposable) / 12
css  (mensuel) = revenuImposable × 1 % / 12

net à payer    = brut − cnssSalarie − irpp − css + remboursementFrais   (frais non imposables)
coût employeur = brut + chargesPatronales
```

Barème annuel IRPP : 0–5 000 → 0 % ; 5 000–20 000 → 26 % ; 20 000–30 000 → 28 % ;
30 000–50 000 → 32 % ; au-delà → 35 %.

**Jours sans solde** : jours calendaires des congés `SANS_SOLDE` à l'état `APPROUVE` qui tombent dans le mois
(un congé à cheval sur deux mois est découpé), plafonnés à 30.

**Exemple vérifié** – salaire de base 3 000, chef de famille, aucune absence ni frais :

| Brut | CNSS | IRPP | CSS | Net à payer | Charges patronales | Coût employeur |
|---|---|---|---|---|---|---|
| 3 000,000 | 275,400 | 568,872 | 25,329 | **2 130,399** | 497,100 | 3 497,100 |

Même profil avec 3 jours sans solde et 100 TND de frais remboursés : retenue 300,000 → brut 2 700,000 → net **2 038,269**.

### API – `/api/paie`

| Méthode | Chemin | Description |
|---|---|---|
| PUT | `/api/paie/profils` | Créer/mettre à jour un profil salarial |
| GET | `/api/paie/profils/{employeId}` | Consulter un profil |
| POST | `/api/paie/bulletins` | Générer un bulletin (201) |
| POST | `/api/paie/bulletins/lot` | Générer tous les bulletins d'un mois (201) |
| GET | `/api/paie/bulletins?employeId=&annee=&mois=&statut=` | Lister |
| GET | `/api/paie/bulletins/{id}` | Détail |
| PUT | `/api/paie/bulletins/{id}/valider` | BROUILLON → VALIDE (comptabilité simulée) |
| PUT | `/api/paie/bulletins/{id}/payer` | VALIDE → PAYE (banque simulée, notes de frais remboursées) |
| DELETE | `/api/paie/bulletins/{id}` | Supprimer un BROUILLON (204) |
| GET | `/api/paie/synthese?annee=&mois=` | Masse salariale et totaux du mois |

---

## 4. Modules simulés et journal des échanges

| Classe | Simule | Appelée par | Réponse |
|---|---|---|---|
| `ComptabiliteSimulee` | Comptabilité | validation d'un bulletin, validation comptable d'une note | référence `ECR-XXXXXXXX` |
| `GestionProjetSimulee` | Gestion de projet | ajout d'une ligne (vérification), validation comptable (imputation) | catalogue en mémoire |
| `BanqueSimulee` | Banque | paiement d'un bulletin | référence `VIR-XXXXXXXX` |

Projets disponibles : `PRJ-001` (actif), `PRJ-002` (actif), `PRJ-003` (actif), `PRJ-004` (**clôturé**) – `GET /api/simulation/projets`.

**Journal des échanges** (`journal_echange`) : chaque appel produit une trace `ENVOI` et une trace `RECEPTION`
(module, opération, référence, contenu, statut `SUCCES`/`ECHEC`, message d'erreur, horodatage).
Consultation : `GET /api/simulation/journal?module=&statut=&limite=` (plus récents d'abord, 500 maximum).

Les traces sont écrites dans une **transaction indépendante** (`REQUIRES_NEW`) : un échange refusé
(projet clôturé, par exemple) reste visible dans le journal même si l'opération métier est annulée.

---

## 5. Modèle de données

Migrations Flyway : `V20261221__creation_simulation.sql`, `V20261222__creation_frais.sql`, `V20261223__creation_paie.sql`.

| Table | Colonnes principales |
|---|---|
| `journal_echange` | module, sens, operation, reference, contenu, statut, message_erreur, date_echange |
| `note_frais` | employe_id → employe, titre, statut, montant_total, dates, decide_par_id, valide_par_id, reference_comptable, **bulletin_paie_id**, date_remboursement |
| `ligne_frais` | note_frais_id → note_frais (cascade), date_depense, categorie, description, montant (> 0), code_projet, justificatif |
| `profil_salarial` | employe_id (unique), salaire_brut_base (> 0), primes_fixes, chef_de_famille, nombre_enfants |
| `bulletin_paie` | employe_id, annee, mois, détail du calcul, statut, reference_comptable, reference_virement, **UNIQUE (employe_id, annee, mois)** |

Montants : `NUMERIC(12,3)`. `note_frais.bulletin_paie_id` n'a volontairement pas de clé étrangère
(les packages restent indépendants côté base).

---

## 6. Configuration

Taux modifiables dans `application-local.properties` (non versionné) ; valeurs par défaut :

```properties
erp.paie.taux-cnss-salarie=0.0918
erp.paie.taux-cnss-patronal=0.1657
erp.paie.taux-css=0.01
```

Barème IRPP, déductions, plafond des frais professionnels et base de 30 jours : `ParametresPaie.parDefaut()`.
Plafonds des notes de frais : enum `CategorieFrais`.

> ⚠️ Les règles de paie sont **simplifiées** et à but pédagogique. Les valeurs doivent être vérifiées
> avec la législation en vigueur avant tout usage réel.

---

## 7. Tests

`mvn test` lance les tests de cette partie :

| Classe | Couverture |
|---|---|
| `CalculPaieServiceTest` | formules : cas standard, absences + primes + frais, petit salaire non imposable, mois entier sans solde |
| `PaieServiceTest` | congés sans solde (dont congé à cheval), frais ajoutés au net, doublon, mois futur, valider, payer, supprimer |
| `FraisServiceTest` | plafond, total de note, soumission sans ligne, qui peut approuver/valider, refus sans motif, validation comptable, annulation |

`CalculPaieService` n'a aucune dépendance (ni base ni Spring) : il se teste directement.

---

## 8. Scénario complet (exemples curl)

Prérequis : application lancée, un employé `2` (manager `1`), un comptable `3`.

```bash
# 1. Note de frais
curl -X POST localhost:8080/api/frais -H 'Content-Type: application/json' \
  -d '{"employeId":2,"titre":"Mission Sfax"}'
curl -X POST localhost:8080/api/frais/1/lignes -H 'Content-Type: application/json' \
  -d '{"dateDepense":"2026-12-10","categorie":"TRANSPORT","description":"Taxi","montant":40.000,"codeProjet":"PRJ-001"}'
curl -X PUT localhost:8080/api/frais/1/soumettre
curl -X PUT localhost:8080/api/frais/1/approuver -H 'Content-Type: application/json' -d '{"decideurId":1,"commentaire":"OK"}'
curl -X PUT localhost:8080/api/frais/1/valider-comptabilite -H 'Content-Type: application/json' -d '{"decideurId":3}'

# 2. Paie
curl -X PUT localhost:8080/api/paie/profils -H 'Content-Type: application/json' \
  -d '{"employeId":2,"salaireBrutBase":3000.000,"chefDeFamille":true,"nombreEnfants":0}'
curl -X POST localhost:8080/api/paie/bulletins -H 'Content-Type: application/json' \
  -d '{"employeId":2,"annee":2026,"mois":11}'
curl -X PUT localhost:8080/api/paie/bulletins/1/valider
curl -X PUT localhost:8080/api/paie/bulletins/1/payer

# 3. Vérifier
curl 'localhost:8080/api/frais/1'                       # statut REMBOURSEE
curl 'localhost:8080/api/paie/synthese?annee=2026&mois=11'
curl 'localhost:8080/api/simulation/journal?limite=20'
```

---

## 9. Limites connues et pistes d'amélioration

- **Sécurité** : `SecurityConfig` est ouverte à tous. Les contrôles de rôle sont faits sur le `decideurId`
  fourni dans la requête ; à remplacer par l'utilisateur authentifié quand l'authentification existera.
- **Paie simplifiée** : pas de prorata pour une embauche en cours de mois, pas d'heures supplémentaires,
  pas de congés maladie/maternité rémunérés spécifiques, pas d'avances sur salaire, pas de PDF de bulletin.
- **Justificatifs** : seul le nom du fichier est enregistré, pas le fichier lui-même.
- **Modules simulés** : réponses toujours positives (sauf projet inconnu/clôturé) ; on pourrait ajouter un mode « panne »
  pour tester la robustesse.
- **Conflit de migrations** : si un coéquipier ajoute un script `V20261221` ou plus, renuméroter les scripts avant fusion.
