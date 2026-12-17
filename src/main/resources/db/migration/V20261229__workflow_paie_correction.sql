ALTER TABLE bulletin_paie
    ADD COLUMN commentaire_correction VARCHAR(500),
    ADD COLUMN decide_par_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
    ADD COLUMN date_decision DATE;
