CREATE TABLE demande_modification_dossier (
    id BIGSERIAL PRIMARY KEY,
    dossier_id BIGINT NOT NULL REFERENCES dossier_employe(id) ON DELETE CASCADE,
    employe_id BIGINT NOT NULL REFERENCES employe(id) ON DELETE CASCADE,
    date_naissance DATE,
    adresse VARCHAR(300),
    telephone VARCHAR(30),
    contact_urgence_nom VARCHAR(100),
    contact_urgence_telephone VARCHAR(30),
    motif VARCHAR(500) NOT NULL,
    statut VARCHAR(30) NOT NULL DEFAULT 'EN_ATTENTE',
    commentaire_rh VARCHAR(500),
    decide_par_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
    date_creation DATE NOT NULL DEFAULT CURRENT_DATE,
    date_decision DATE
);

CREATE INDEX idx_demande_modif_dossier ON demande_modification_dossier (dossier_id);
CREATE INDEX idx_demande_modif_employe ON demande_modification_dossier (employe_id);

CREATE TABLE justificatif_modification_dossier (
    id BIGSERIAL PRIMARY KEY,
    demande_id BIGINT NOT NULL REFERENCES demande_modification_dossier(id) ON DELETE CASCADE,
    type_document VARCHAR(30) NOT NULL,
    nom_fichier VARCHAR(200) NOT NULL,
    chemin VARCHAR(500),
    date_ajout DATE NOT NULL DEFAULT CURRENT_DATE
);

CREATE INDEX idx_justif_modif_demande ON justificatif_modification_dossier (demande_id);
