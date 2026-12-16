CREATE TABLE profil_salarial (
    id BIGSERIAL PRIMARY KEY,
    employe_id BIGINT NOT NULL UNIQUE REFERENCES employe(id) ON DELETE CASCADE,
    salaire_brut_base NUMERIC(12,3) NOT NULL CHECK (salaire_brut_base > 0),
    primes_fixes NUMERIC(12,3) NOT NULL DEFAULT 0,
    chef_de_famille BOOLEAN NOT NULL DEFAULT FALSE,
    nombre_enfants INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE bulletin_paie (
    id BIGSERIAL PRIMARY KEY,
    employe_id BIGINT NOT NULL REFERENCES employe(id) ON DELETE CASCADE,
    annee INTEGER NOT NULL,
    mois INTEGER NOT NULL CHECK (mois BETWEEN 1 AND 12),
    salaire_base NUMERIC(12,3) NOT NULL,
    primes_fixes NUMERIC(12,3) NOT NULL,
    prime_exceptionnelle NUMERIC(12,3) NOT NULL,
    jours_absence_non_payee INTEGER NOT NULL DEFAULT 0,
    retenue_absence NUMERIC(12,3) NOT NULL,
    salaire_brut NUMERIC(12,3) NOT NULL,
    cnss_salarie NUMERIC(12,3) NOT NULL,
    irpp NUMERIC(12,3) NOT NULL,
    css NUMERIC(12,3) NOT NULL,
    remboursement_frais NUMERIC(12,3) NOT NULL,
    net_a_payer NUMERIC(12,3) NOT NULL,
    charges_patronales NUMERIC(12,3) NOT NULL,
    cout_employeur NUMERIC(12,3) NOT NULL,
    statut VARCHAR(20) NOT NULL DEFAULT 'BROUILLON',
    reference_comptable VARCHAR(50),
    reference_virement VARCHAR(50),
    date_generation DATE NOT NULL DEFAULT CURRENT_DATE,
    date_paiement DATE,
    CONSTRAINT uq_bulletin_employe_periode UNIQUE (employe_id, annee, mois)
);

CREATE INDEX idx_bulletin_periode ON bulletin_paie (annee, mois);
