CREATE TABLE employe (
                         id BIGSERIAL PRIMARY KEY,
                         matricule VARCHAR(30) NOT NULL UNIQUE,
                         nom VARCHAR(100) NOT NULL,
                         prenom VARCHAR(100) NOT NULL,
                         email VARCHAR(150) NOT NULL UNIQUE,
                         telephone VARCHAR(30),
                         poste VARCHAR(100) NOT NULL,
                         departement VARCHAR(100) NOT NULL,
                         date_embauche DATE NOT NULL,
                         manager_id BIGINT REFERENCES employe(id) ON DELETE SET NULL,
                         role VARCHAR(30) NOT NULL DEFAULT 'EMPLOYE',
                         statut VARCHAR(30) NOT NULL DEFAULT 'ACTIF',
                         date_creation DATE NOT NULL DEFAULT CURRENT_DATE
);
