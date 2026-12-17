ALTER TABLE offre_emploi
    ADD COLUMN commentaire_direction VARCHAR(500),
    ADD COLUMN date_soumission DATE,
    ADD COLUMN date_decision_direction DATE,
    ADD COLUMN decide_par_id BIGINT REFERENCES employe(id) ON DELETE SET NULL;
