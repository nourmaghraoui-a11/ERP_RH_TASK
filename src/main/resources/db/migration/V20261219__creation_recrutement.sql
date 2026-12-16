CREATE TABLE offre_emploi (
                              id BIGSERIAL PRIMARY KEY,
                              titre VARCHAR(150) NOT NULL,
                              description VARCHAR(2000) NOT NULL,
                              poste VARCHAR(100) NOT NULL,
                              departement VARCHAR(100) NOT NULL,
                              type_contrat VARCHAR(30) NOT NULL,
                              lieu VARCHAR(150),
                              salaire_min NUMERIC(12, 2),
                              salaire_max NUMERIC(12, 2),
                              nombre_postes INTEGER NOT NULL DEFAULT 1,
                              statut VARCHAR(20) NOT NULL DEFAULT 'BROUILLON',
                              responsable_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
                              date_publication DATE,
                              date_cloture DATE,
                              date_creation DATE NOT NULL DEFAULT CURRENT_DATE
);

CREATE TABLE candidat (
                          id BIGSERIAL PRIMARY KEY,
                          nom VARCHAR(100) NOT NULL,
                          prenom VARCHAR(100) NOT NULL,
                          email VARCHAR(150) NOT NULL UNIQUE,
                          telephone VARCHAR(30),
                          cv_url VARCHAR(500),
                          linkedin_url VARCHAR(300),
                          competences VARCHAR(1000),
                          date_creation DATE NOT NULL DEFAULT CURRENT_DATE
);

CREATE TABLE candidature (
                             id BIGSERIAL PRIMARY KEY,
                             offre_id BIGINT NOT NULL REFERENCES offre_emploi(id) ON DELETE CASCADE,
                             candidat_id BIGINT NOT NULL REFERENCES candidat(id) ON DELETE CASCADE,
                             statut VARCHAR(20) NOT NULL DEFAULT 'RECUE',
                             lettre_motivation VARCHAR(2000),
                             commentaire_rh VARCHAR(1000),
                             date_candidature DATE NOT NULL DEFAULT CURRENT_DATE,
                             UNIQUE (offre_id, candidat_id)
);

CREATE TABLE entretien (
                           id BIGSERIAL PRIMARY KEY,
                           candidature_id BIGINT NOT NULL REFERENCES candidature(id) ON DELETE CASCADE,
                           date_heure TIMESTAMP NOT NULL,
                           type_entretien VARCHAR(20) NOT NULL,
                           evaluateur_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
                           lieu_ou_lien VARCHAR(300),
                           statut VARCHAR(20) NOT NULL DEFAULT 'PLANIFIE',
                           note INTEGER,
                           compte_rendu VARCHAR(1000)
);
