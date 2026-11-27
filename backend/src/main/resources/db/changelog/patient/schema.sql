--liquibase formatted sql

--changeset vinamedic:patient:001-patient
-- Patients et identifiants (ADR 0006) : aucune valeur d'identifiant en clair ; empreinte HMAC pour la recherche exacte.
CREATE SCHEMA IF NOT EXISTS patient;
CREATE TABLE patient.patient (
    locataire_id   UUID         NOT NULL,
    id             UUID         NOT NULL,
    nom            VARCHAR(100) NOT NULL,
    prenom         VARCHAR(100) NOT NULL,
    nom_normalise  VARCHAR(100) NOT NULL,
    date_naissance DATE         NOT NULL,
    etat_identite  VARCHAR(12)  NOT NULL CONSTRAINT patient_etat_ck CHECK (etat_identite IN ('PROVISOIRE', 'CONFIRMEE', 'FUSIONNEE')),
    cree_le        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT patient_pk PRIMARY KEY (locataire_id, id)
);
-- Recherche par préfixe du nom normalisé (LIKE 'X%') et par date de naissance, toujours dans le tenant.
CREATE INDEX patient_nom_idx ON patient.patient (locataire_id, nom_normalise text_pattern_ops, prenom, id);
CREATE INDEX patient_naissance_idx ON patient.patient (locataire_id, date_naissance, id);

CREATE TABLE patient.identifiant_patient (
    locataire_id        UUID        NOT NULL,
    id                  UUID        NOT NULL,
    patient_id          UUID        NOT NULL,
    type_identifiant_id UUID        NOT NULL,
    installation_id     UUID,
    valeur_chiffree     BYTEA       NOT NULL,
    empreinte           BYTEA       NOT NULL,
    longueur            SMALLINT    NOT NULL CONSTRAINT identifiant_patient_longueur_ck CHECK (longueur BETWEEN 1 AND 64),
    suffixe_visible     VARCHAR(4)  NOT NULL,
    est_unique          BOOLEAN     NOT NULL,
    cree_le             TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT identifiant_patient_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT identifiant_patient_patient_fk FOREIGN KEY (locataire_id, patient_id)
        REFERENCES patient.patient (locataire_id, id)
);
-- Une valeur d'un type unique n'appartient qu'à un patient du tenant (par installation pour un type de portée installation).
CREATE UNIQUE INDEX identifiant_patient_valeur_uk ON patient.identifiant_patient
    (locataire_id, type_identifiant_id, installation_id, empreinte) NULLS NOT DISTINCT WHERE est_unique;
-- Invariant de l'agrégat, aussi garanti en base : un identifiant par type et par portée pour un patient.
CREATE UNIQUE INDEX identifiant_patient_type_uk ON patient.identifiant_patient
    (locataire_id, patient_id, type_identifiant_id, installation_id) NULLS NOT DISTINCT;
CREATE INDEX identifiant_patient_recherche_idx ON patient.identifiant_patient (locataire_id, type_identifiant_id, empreinte);
--rollback DROP TABLE patient.identifiant_patient;
--rollback DROP TABLE patient.patient;
--rollback DROP SCHEMA patient;

--changeset vinamedic:patient:002-isolation-locataire
ALTER TABLE patient.patient ENABLE ROW LEVEL SECURITY;
ALTER TABLE patient.patient FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON patient.patient
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE patient.identifiant_patient ENABLE ROW LEVEL SECURITY;
ALTER TABLE patient.identifiant_patient FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON patient.identifiant_patient
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
--rollback DROP POLICY isolation_locataire ON patient.identifiant_patient;
--rollback DROP POLICY isolation_locataire ON patient.patient;

--changeset vinamedic:patient:003-droits-application
GRANT USAGE ON SCHEMA patient TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON patient.patient TO ${role_application};
GRANT SELECT, INSERT ON patient.identifiant_patient TO ${role_application};
--rollback REVOKE ALL ON patient.identifiant_patient FROM ${role_application};
--rollback REVOKE ALL ON patient.patient FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA patient FROM ${role_application};

--changeset vinamedic:patient:004-sexe
-- ST-13 bis : sexe du patient (valeur du catalogue des sexes désigné par le tenant) et paramètres du module.
ALTER TABLE patient.patient ADD COLUMN sexe_id UUID;
CREATE TABLE patient.parametres (
    locataire_id       UUID NOT NULL,
    catalogue_sexes_id UUID,
    CONSTRAINT parametres_pk PRIMARY KEY (locataire_id)
);
ALTER TABLE patient.parametres ENABLE ROW LEVEL SECURITY;
ALTER TABLE patient.parametres FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON patient.parametres
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON patient.parametres TO ${role_application};
--rollback REVOKE ALL ON patient.parametres FROM ${role_application};
--rollback DROP TABLE patient.parametres;
--rollback ALTER TABLE patient.patient DROP COLUMN sexe_id;
