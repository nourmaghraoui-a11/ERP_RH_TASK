CREATE TABLE journal_echange (
    id BIGSERIAL PRIMARY KEY,
    module VARCHAR(30) NOT NULL,
    sens VARCHAR(20) NOT NULL,
    operation VARCHAR(80) NOT NULL,
    reference VARCHAR(100),
    contenu VARCHAR(2000),
    statut VARCHAR(20) NOT NULL DEFAULT 'SUCCES',
    message_erreur VARCHAR(500),
    date_echange TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_journal_echange_date ON journal_echange (date_echange DESC);
