CREATE TABLE demande_conge (
                               id BIGSERIAL PRIMARY KEY,
                               employe_id BIGINT NOT NULL,
                               type_conge VARCHAR(30) NOT NULL,
                               date_debut DATE NOT NULL,
                               date_fin DATE NOT NULL,
                               motif VARCHAR(500),
                               statut VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE',
                               date_demande DATE NOT NULL DEFAULT CURRENT_DATE,
                               commentaire_manager VARCHAR(500)
);