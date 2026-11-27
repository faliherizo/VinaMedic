--liquibase formatted sql

--changeset vinamedic:pharmacie:001-antimicrobien
-- VM-01 : référentiel des antimicrobiens du tenant (EF-02, EF-19, EF-24). Aucune molécule, classe ni voie n'est versionnée ici
-- (ADR 0005) : tout est donnée du tenant. Persistance Spring Data JPA / Hibernate (ADR 0009).
CREATE SCHEMA IF NOT EXISTS pharmacie;
CREATE TABLE pharmacie.antimicrobien (
    locataire_id UUID        NOT NULL,
    id           UUID        NOT NULL,
    code         VARCHAR(40) NOT NULL,
    abreviation  VARCHAR(20) NOT NULL,
    code_atc     VARCHAR(7)  NOT NULL CONSTRAINT antimicrobien_atc_ck CHECK (code_atc ~ '^[A-Z][0-9]{2}[A-Z]{2}[0-9]{2}$'),
    CONSTRAINT antimicrobien_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT antimicrobien_code_uk UNIQUE (locataire_id, code)
);
CREATE TABLE pharmacie.libelle_antimicrobien (
    locataire_id     UUID         NOT NULL,
    antimicrobien_id UUID         NOT NULL,
    langue           VARCHAR(20)  NOT NULL,
    libelle          VARCHAR(120) NOT NULL,
    CONSTRAINT libelle_antimicrobien_pk PRIMARY KEY (locataire_id, antimicrobien_id, langue),
    CONSTRAINT libelle_antimicrobien_fk FOREIGN KEY (locataire_id, antimicrobien_id)
        REFERENCES pharmacie.antimicrobien (locataire_id, id)
);
-- DDD de référence par voie et date d'effet : une révision de l'OMS est une nouvelle ligne, jamais une mise à jour (EF-19).
CREATE TABLE pharmacie.ddd_reference (
    locataire_id     UUID          NOT NULL,
    antimicrobien_id UUID          NOT NULL,
    voie             VARCHAR(20)   NOT NULL,
    effet_du         DATE          NOT NULL,
    quantite         NUMERIC(11,4) NOT NULL CONSTRAINT ddd_quantite_ck CHECK (quantite > 0),
    unite            VARCHAR(10)   NOT NULL,
    CONSTRAINT ddd_reference_pk PRIMARY KEY (locataire_id, antimicrobien_id, voie, effet_du),
    CONSTRAINT ddd_reference_fk FOREIGN KEY (locataire_id, antimicrobien_id)
        REFERENCES pharmacie.antimicrobien (locataire_id, id)
);
-- Périodes « sous surveillance » : début inclus, fin exclue (NULL = en cours), jamais effacées (EF-24).
CREATE TABLE pharmacie.periode_surveillance (
    locataire_id     UUID NOT NULL,
    antimicrobien_id UUID NOT NULL,
    debut            DATE NOT NULL,
    fin              DATE,
    CONSTRAINT periode_surveillance_pk PRIMARY KEY (locataire_id, antimicrobien_id, debut),
    CONSTRAINT periode_surveillance_ck CHECK (fin IS NULL OR fin >= debut),
    CONSTRAINT periode_surveillance_fk FOREIGN KEY (locataire_id, antimicrobien_id)
        REFERENCES pharmacie.antimicrobien (locataire_id, id)
);
--rollback DROP TABLE pharmacie.periode_surveillance;
--rollback DROP TABLE pharmacie.ddd_reference;
--rollback DROP TABLE pharmacie.libelle_antimicrobien;
--rollback DROP TABLE pharmacie.antimicrobien;
--rollback DROP SCHEMA pharmacie;

--changeset vinamedic:pharmacie:002-isolation
ALTER TABLE pharmacie.antimicrobien ENABLE ROW LEVEL SECURITY;
ALTER TABLE pharmacie.antimicrobien FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pharmacie.antimicrobien
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pharmacie.libelle_antimicrobien ENABLE ROW LEVEL SECURITY;
ALTER TABLE pharmacie.libelle_antimicrobien FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pharmacie.libelle_antimicrobien
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pharmacie.ddd_reference ENABLE ROW LEVEL SECURITY;
ALTER TABLE pharmacie.ddd_reference FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pharmacie.ddd_reference
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pharmacie.periode_surveillance ENABLE ROW LEVEL SECURITY;
ALTER TABLE pharmacie.periode_surveillance FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pharmacie.periode_surveillance
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA pharmacie TO ${role_application};
-- Un antimicrobien ne se supprime jamais ; ses lignes filles sont réécrites par Hibernate (collections d'éléments), l'historique
-- (DDD, périodes) étant garanti par l'agrégat.
GRANT SELECT, INSERT, UPDATE ON pharmacie.antimicrobien TO ${role_application};
GRANT SELECT, INSERT, UPDATE, DELETE ON pharmacie.libelle_antimicrobien, pharmacie.ddd_reference, pharmacie.periode_surveillance
    TO ${role_application};
--rollback REVOKE ALL ON pharmacie.antimicrobien, pharmacie.libelle_antimicrobien, pharmacie.ddd_reference, pharmacie.periode_surveillance FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA pharmacie FROM ${role_application};
