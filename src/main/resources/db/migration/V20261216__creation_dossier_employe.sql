CREATE TABLE dossier_employe (
                                 id BIGSERIAL PRIMARY KEY,
                                 employe_id BIGINT NOT NULL UNIQUE,
                                 date_naissance DATE,
                                 adresse VARCHAR(300),
                                 telephone VARCHAR(30),
                                 contact_urgence_nom VARCHAR(100),
                                 contact_urgence_telephone VARCHAR(30),
                                 poste VARCHAR(100),
                                 departement VARCHAR(100),
                                 date_embauche DATE,
                                 type_contrat VARCHAR(30)
);

CREATE TABLE document_employe (
                                  id BIGSERIAL PRIMARY KEY,
                                  dossier_id BIGINT NOT NULL REFERENCES dossier_employe(id) ON DELETE CASCADE,
                                  type_document VARCHAR(30) NOT NULL,
                                  nom_fichier VARCHAR(200) NOT NULL,
                                  chemin VARCHAR(500),
                                  date_ajout DATE NOT NULL DEFAULT CURRENT_DATE
);