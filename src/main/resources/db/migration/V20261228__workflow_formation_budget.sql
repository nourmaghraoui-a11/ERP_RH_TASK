ALTER TABLE formation
    ADD COLUMN cout NUMERIC(12,3) NOT NULL DEFAULT 0,
    ADD COLUMN actif BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE inscription_formation
    ADD COLUMN motif_demande VARCHAR(500),
    ADD COLUMN commentaire_decision VARCHAR(500),
    ADD COLUMN decide_par_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
    ADD COLUMN date_decision DATE,
    ADD COLUMN reference_budget VARCHAR(50);

CREATE TABLE budget_formation (
    annee INTEGER PRIMARY KEY,
    montant_alloue NUMERIC(12,3) NOT NULL DEFAULT 0 CHECK (montant_alloue >= 0),
    montant_engage NUMERIC(12,3) NOT NULL DEFAULT 0 CHECK (montant_engage >= 0 AND montant_engage <= montant_alloue)
);

CREATE TABLE engagement_budget_formation (
    id BIGSERIAL PRIMARY KEY,
    inscription_id BIGINT NOT NULL UNIQUE REFERENCES inscription_formation(id) ON DELETE CASCADE,
    annee INTEGER NOT NULL REFERENCES budget_formation(annee),
    montant NUMERIC(12,3) NOT NULL CHECK (montant >= 0),
    reference_budget VARCHAR(50) NOT NULL,
    statut VARCHAR(20) NOT NULL DEFAULT 'ENGAGE',
    date_engagement DATE NOT NULL DEFAULT CURRENT_DATE,
    date_liberation DATE
);

CREATE INDEX idx_engagement_budget_annee ON engagement_budget_formation (annee);
