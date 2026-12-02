--liquibase formatted sql

--changeset vinamedic:rapport:001-modeles
-- VM-15 : modèles de rapport préconfigurés (EF-05, ADR 0055). Les rapports se calculent à la lecture : aucun résultat conservé.
-- Les critères (type, filtres, regroupement, période fixe ou glissante) sont du JSON validé par l'application.
CREATE SCHEMA IF NOT EXISTS rapport;
CREATE TABLE rapport.modele_rapport (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    code         VARCHAR(40)  NOT NULL,
    libelles     JSONB        NOT NULL,
    type         VARCHAR(20)  NOT NULL,
    criteres     JSONB        NOT NULL,
    version      BIGINT       NOT NULL DEFAULT 0,
    modifie_par  VARCHAR(200),
    modifie_le   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT modele_rapport_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT modele_rapport_code_uk UNIQUE (locataire_id, code)
);
ALTER TABLE rapport.modele_rapport ENABLE ROW LEVEL SECURITY;
ALTER TABLE rapport.modele_rapport FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON rapport.modele_rapport
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA rapport TO ${role_application};
GRANT SELECT, INSERT ON rapport.modele_rapport TO ${role_application};
GRANT UPDATE (libelles, type, criteres, version, modifie_par, modifie_le) ON rapport.modele_rapport TO ${role_application};
--rollback DROP TABLE rapport.modele_rapport;
--rollback DROP SCHEMA rapport;
