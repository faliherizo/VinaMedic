--liquibase formatted sql

--changeset vinamedic:laboratoire:001-resultat
-- Paramètres du laboratoire du tenant et résultats reçus des systèmes sources, avec leurs versions (ST-01 bis).
-- Persistance Spring Data JPA / Hibernate (ADR 0009). Aucun contenu de message n'est conservé (ENF-021).
CREATE SCHEMA IF NOT EXISTS laboratoire;
CREATE TABLE laboratoire.parametres (
    locataire_id            UUID        NOT NULL,
    catalogue_specimens_id  UUID,
    catalogue_organismes_id UUID,
    codes_observation       TEXT[]      NOT NULL DEFAULT '{}',
    CONSTRAINT parametres_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_codes_ck CHECK (cardinality(codes_observation) <= 20)
);
CREATE TABLE laboratoire.resultat (
    locataire_id       UUID        NOT NULL,
    id                 UUID        NOT NULL,
    patient_id         UUID        NOT NULL,
    systeme_source     VARCHAR(30) NOT NULL,
    identifiant_source VARCHAR(50) NOT NULL,
    recu_le            TIMESTAMPTZ NOT NULL,
    CONSTRAINT resultat_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT resultat_origine_uk UNIQUE (locataire_id, systeme_source, identifiant_source)
);
CREATE INDEX resultat_patient_ix ON laboratoire.resultat (locataire_id, patient_id, recu_le DESC);
CREATE TABLE laboratoire.version_resultat (
    locataire_id     UUID        NOT NULL,
    resultat_id      UUID        NOT NULL,
    rang             INTEGER     NOT NULL CONSTRAINT version_rang_ck CHECK (rang BETWEEN 0 AND 49),
    statut           VARCHAR(20) NOT NULL CONSTRAINT version_statut_ck CHECK (statut IN ('PRELIMINAIRE', 'FINAL', 'CORRIGE')),
    sejour_id        UUID,
    type_specimen_id UUID        NOT NULL,
    organismes       UUID[]      NOT NULL,
    preleve_le       TIMESTAMP   NOT NULL,
    recu_le          TIMESTAMPTZ NOT NULL,
    CONSTRAINT version_resultat_pk PRIMARY KEY (locataire_id, resultat_id, rang),
    CONSTRAINT version_resultat_fk FOREIGN KEY (locataire_id, resultat_id)
        REFERENCES laboratoire.resultat (locataire_id, id)
);
--rollback DROP TABLE laboratoire.version_resultat;
--rollback DROP TABLE laboratoire.resultat;
--rollback DROP TABLE laboratoire.parametres;
--rollback DROP SCHEMA laboratoire;

--changeset vinamedic:laboratoire:002-isolation
ALTER TABLE laboratoire.parametres ENABLE ROW LEVEL SECURITY;
ALTER TABLE laboratoire.parametres FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON laboratoire.parametres
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE laboratoire.resultat ENABLE ROW LEVEL SECURITY;
ALTER TABLE laboratoire.resultat FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON laboratoire.resultat
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE laboratoire.version_resultat ENABLE ROW LEVEL SECURITY;
ALTER TABLE laboratoire.version_resultat FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON laboratoire.version_resultat
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA laboratoire TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON laboratoire.parametres, laboratoire.resultat TO ${role_application};
-- Les versions s'ajoutent ou se réécrivent par Hibernate (collection ordonnée) ; jamais de suppression d'un résultat.
GRANT SELECT, INSERT, UPDATE, DELETE ON laboratoire.version_resultat TO ${role_application};
--rollback REVOKE ALL ON laboratoire.parametres, laboratoire.resultat, laboratoire.version_resultat FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA laboratoire FROM ${role_application};
