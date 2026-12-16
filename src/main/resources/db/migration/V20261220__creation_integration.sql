CREATE TABLE parcours_integration (
                                      id BIGSERIAL PRIMARY KEY,
                                      employe_id BIGINT NOT NULL UNIQUE REFERENCES employe(id) ON DELETE CASCADE,
                                      tuteur_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
                                      date_debut DATE NOT NULL,
                                      date_fin_prevue DATE NOT NULL,
                                      date_fin_reelle DATE,
                                      statut VARCHAR(20) NOT NULL DEFAULT 'EN_COURS',
                                      commentaire VARCHAR(1000)
);

CREATE TABLE tache_integration (
                                   id BIGSERIAL PRIMARY KEY,
                                   parcours_id BIGINT NOT NULL REFERENCES parcours_integration(id) ON DELETE CASCADE,
                                   titre VARCHAR(150) NOT NULL,
                                   description VARCHAR(500),
                                   categorie VARCHAR(30) NOT NULL,
                                   responsable_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
                                   date_echeance DATE,
                                   statut VARCHAR(20) NOT NULL DEFAULT 'A_FAIRE',
                                   obligatoire BOOLEAN NOT NULL DEFAULT TRUE,
                                   date_completion DATE
);
