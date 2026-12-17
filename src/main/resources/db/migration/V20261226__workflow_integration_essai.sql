ALTER TABLE parcours_integration
    ADD COLUMN decision_periode_essai VARCHAR(20),
    ADD COLUMN date_evaluation_essai DATE,
    ADD COLUMN evaluateur_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
    ADD COLUMN commentaire_evaluation VARCHAR(1000);
