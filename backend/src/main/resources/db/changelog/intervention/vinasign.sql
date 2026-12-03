--liquibase formatted sql

--changeset vinamedic:intervention:vm13e-001-cachet-vinasign
-- VM-13e (ADR 0062) : troisième stratégie de signature, le cachet de l'organisation chez VinaSign. Le sceau d'une note scellée par
-- VinaSign est un CMS détaché horodaté, chaîne de certificats comprise (plusieurs kilo-octets en Base64) : la colonne passe en TEXT,
-- aucune valeur n'est réécrite.
ALTER TABLE intervention.parametres_notes DROP CONSTRAINT parametres_notes_signature_ck;
ALTER TABLE intervention.parametres_notes ADD CONSTRAINT parametres_notes_signature_ck
    CHECK (strategie_signature IN ('PLATEFORME', 'ETABLISSEMENT', 'VINASIGN'));
ALTER TABLE intervention.signature_note ALTER COLUMN sceau TYPE TEXT;
--rollback ALTER TABLE intervention.signature_note ALTER COLUMN sceau TYPE VARCHAR(700);
--rollback ALTER TABLE intervention.parametres_notes DROP CONSTRAINT parametres_notes_signature_ck;
--rollback ALTER TABLE intervention.parametres_notes ADD CONSTRAINT parametres_notes_signature_ck CHECK (strategie_signature IN ('PLATEFORME', 'ETABLISSEMENT'));
