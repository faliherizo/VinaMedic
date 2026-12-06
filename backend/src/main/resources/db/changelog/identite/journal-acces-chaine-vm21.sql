--liquibase formatted sql

--changeset vinamedic:identite:vm21-journal-acces-chaine
-- VM-21 (EF-34, DV-4.8) : le journal des accès devient une chaîne d'empreintes. Chaque entrée porte son rang dans la chaîne du
-- tenant, l'empreinte du maillon précédent et la sienne (SHA-256 hexadécimal) ; la tête du tenant, verrouillée le temps d'une
-- écriture, sérialise les rangs et garde l'horodatage du dernier maillon : le suivant lui est strictement postérieur. Les entrées antérieures restent hors chaîne (colonnes vides) : leur contenu n'a jamais été
-- empreinté et aucune empreinte calculée après coup ne prouverait qu'il est d'origine.
ALTER TABLE identite.journal_acces ADD COLUMN rang BIGINT;
ALTER TABLE identite.journal_acces ADD COLUMN precedente VARCHAR(64);
ALTER TABLE identite.journal_acces ADD COLUMN empreinte VARCHAR(64);
ALTER TABLE identite.journal_acces ADD CONSTRAINT journal_acces_chainage_ck
    CHECK ((rang IS NULL AND precedente IS NULL AND empreinte IS NULL)
        OR (rang >= 1 AND precedente IS NOT NULL AND empreinte IS NOT NULL));
CREATE UNIQUE INDEX journal_acces_rang_ux ON identite.journal_acces (locataire_id, rang) WHERE rang IS NOT NULL;
CREATE INDEX journal_acces_nature_ix ON identite.journal_acces (locataire_id, nature, horodatage DESC);
CREATE INDEX journal_acces_sujet_ix ON identite.journal_acces (locataire_id, sujet, horodatage DESC);
CREATE TABLE identite.tete_journal_acces (
    locataire_id UUID        NOT NULL,
    rang         BIGINT      NOT NULL,
    empreinte    VARCHAR(64) NOT NULL,
    horodatage   TIMESTAMPTZ,
    CONSTRAINT tete_journal_acces_pk PRIMARY KEY (locataire_id),
    CONSTRAINT tete_journal_acces_rang_ck CHECK (rang >= 0)
);
ALTER TABLE identite.tete_journal_acces ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.tete_journal_acces FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.tete_journal_acces
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON identite.tete_journal_acces TO ${role_application};
--rollback DROP TABLE identite.tete_journal_acces;
--rollback DROP INDEX identite.journal_acces_sujet_ix;
--rollback DROP INDEX identite.journal_acces_nature_ix;
--rollback DROP INDEX identite.journal_acces_rang_ux;
--rollback ALTER TABLE identite.journal_acces DROP CONSTRAINT journal_acces_chainage_ck;
--rollback ALTER TABLE identite.journal_acces DROP COLUMN empreinte;
--rollback ALTER TABLE identite.journal_acces DROP COLUMN precedente;
--rollback ALTER TABLE identite.journal_acces DROP COLUMN rang;
