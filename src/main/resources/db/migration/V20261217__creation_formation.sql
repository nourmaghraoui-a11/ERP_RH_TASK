CREATE TABLE formation (
                           id BIGSERIAL PRIMARY KEY,
                           titre VARCHAR(150) NOT NULL,
                           description VARCHAR(1000),
                           date_debut DATE NOT NULL,
                           date_fin DATE NOT NULL,
                           duree_heures INTEGER NOT NULL,
                           places_max INTEGER NOT NULL
);

CREATE TABLE inscription_formation (
                                       id BIGSERIAL PRIMARY KEY,
                                       formation_id BIGINT NOT NULL REFERENCES formation(id) ON DELETE CASCADE,
                                       employe_id BIGINT NOT NULL,
                                       statut VARCHAR(20) NOT NULL DEFAULT 'INSCRIT',
                                       date_inscription DATE NOT NULL DEFAULT CURRENT_DATE,
                                       UNIQUE (formation_id, employe_id)
);