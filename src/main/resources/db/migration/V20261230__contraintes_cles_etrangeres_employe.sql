DO $$
DECLARE
    v_orphelins BIGINT;
    v_type_employe TEXT;
    v_type_colonne TEXT;
    v_table TEXT;
BEGIN
    IF to_regclass('public.employe') IS NULL THEN
        RAISE EXCEPTION 'Migration impossible : la table employe est introuvable.';
    END IF;

    SELECT data_type INTO v_type_employe
    FROM information_schema.columns
    WHERE table_schema = 'public' AND table_name = 'employe' AND column_name = 'id';

    IF v_type_employe IS NULL THEN
        RAISE EXCEPTION 'Migration impossible : la colonne employe.id est introuvable.';
    END IF;

    FOREACH v_table IN ARRAY ARRAY['demande_conge', 'dossier_employe', 'inscription_formation']
    LOOP
        IF to_regclass('public.' || v_table) IS NULL THEN
            RAISE EXCEPTION 'Migration impossible : la table % est introuvable.', v_table;
        END IF;

        SELECT data_type INTO v_type_colonne
        FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = v_table AND column_name = 'employe_id';

        IF v_type_colonne IS NULL THEN
            RAISE EXCEPTION 'Migration impossible : la colonne %.employe_id est introuvable.', v_table;
        END IF;

        IF v_type_colonne <> v_type_employe THEN
            RAISE EXCEPTION 'Type incompatible sur %.employe_id (%) vs employe.id (%).',
                v_table, v_type_colonne, v_type_employe;
        END IF;

        EXECUTE format(
            'SELECT COUNT(*) FROM public.%I t WHERE NOT EXISTS (SELECT 1 FROM public.employe e WHERE e.id = t.employe_id)',
            v_table
        ) INTO v_orphelins;

        IF v_orphelins > 0 THEN
            RAISE EXCEPTION 'Données orphelines détectées dans % : % ligne(s) sans employé correspondant.',
                v_table, v_orphelins;
        END IF;
    END LOOP;
END $$;

ALTER TABLE demande_conge
    ADD CONSTRAINT fk_demande_conge_employe
    FOREIGN KEY (employe_id) REFERENCES employe(id) ON DELETE RESTRICT;

ALTER TABLE dossier_employe
    ADD CONSTRAINT fk_dossier_employe_employe
    FOREIGN KEY (employe_id) REFERENCES employe(id) ON DELETE RESTRICT;

ALTER TABLE inscription_formation
    ADD CONSTRAINT fk_inscription_formation_employe
    FOREIGN KEY (employe_id) REFERENCES employe(id) ON DELETE RESTRICT;
