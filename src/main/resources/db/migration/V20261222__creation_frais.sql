CREATE TABLE note_frais (
    id BIGSERIAL PRIMARY KEY,
    employe_id BIGINT NOT NULL REFERENCES employe(id) ON DELETE CASCADE,
    titre VARCHAR(150) NOT NULL,
    statut VARCHAR(20) NOT NULL DEFAULT 'BROUILLON',
    montant_total NUMERIC(12,3) NOT NULL DEFAULT 0,
    date_creation DATE NOT NULL DEFAULT CURRENT_DATE,
    date_soumission DATE,
    decide_par_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
    date_decision DATE,
    commentaire_decision VARCHAR(500),
    valide_par_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
    date_validation DATE,
    reference_comptable VARCHAR(50),
    bulletin_paie_id BIGINT,
    date_remboursement DATE
);

CREATE INDEX idx_note_frais_employe ON note_frais (employe_id);
CREATE INDEX idx_note_frais_statut ON note_frais (statut);

CREATE TABLE ligne_frais (
    id BIGSERIAL PRIMARY KEY,
    note_frais_id BIGINT NOT NULL REFERENCES note_frais(id) ON DELETE CASCADE,
    date_depense DATE NOT NULL,
    categorie VARCHAR(30) NOT NULL,
    description VARCHAR(300) NOT NULL,
    montant NUMERIC(12,3) NOT NULL CHECK (montant > 0),
    code_projet VARCHAR(30),
    justificatif VARCHAR(200)
);

CREATE INDEX idx_ligne_frais_note ON ligne_frais (note_frais_id);
