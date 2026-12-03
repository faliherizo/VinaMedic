--liquibase formatted sql

--changeset vinamedic:intervention:vm13d-001-cachet-etablissement
-- VM-13d (ADR 0061) : qui scelle les notes du tenant (PLATEFORME par défaut, ETABLISSEMENT : certificat de l'établissement au
-- coffre). Un sceau RSA (jusqu'à 4 096 bits) tient en 684 caractères Base64 : la colonne s'élargit, aucune valeur n'est réécrite.
ALTER TABLE intervention.parametres_notes ADD COLUMN strategie_signature VARCHAR(20) NOT NULL DEFAULT 'PLATEFORME'
    CONSTRAINT parametres_notes_signature_ck CHECK (strategie_signature IN ('PLATEFORME', 'ETABLISSEMENT'));
ALTER TABLE intervention.signature_note ALTER COLUMN sceau TYPE VARCHAR(700);
--rollback ALTER TABLE intervention.signature_note ALTER COLUMN sceau TYPE VARCHAR(200);
--rollback ALTER TABLE intervention.parametres_notes DROP COLUMN strategie_signature;
