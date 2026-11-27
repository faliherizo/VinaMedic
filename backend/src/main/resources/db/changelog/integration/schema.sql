--liquibase formatted sql

--changeset vinamedic:integration:001-connecteur
-- Connecteurs des systèmes sources et trace des messages reçus (ST-01). Persistance Spring Data JPA / Hibernate (ADR 0009).
-- La trace ne contient jamais le contenu du message (ENF-021) : en-tête, issue et motif seulement.
CREATE SCHEMA IF NOT EXISTS integration;
CREATE TABLE integration.connecteur (
    locataire_id    UUID         NOT NULL,
    id              UUID         NOT NULL,
    code            VARCHAR(40)  NOT NULL,
    nom             VARCHAR(120) NOT NULL,
    systeme_source  VARCHAR(30)  NOT NULL,
    installation_id UUID         NOT NULL,
    type_dossier    VARCHAR(30)  NOT NULL,
    type_provincial VARCHAR(30),
    actif           BOOLEAN      NOT NULL,
    cree_le         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT connecteur_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT connecteur_code_uk UNIQUE (locataire_id, code)
);
CREATE TABLE integration.message (
    locataire_id  UUID         NOT NULL,
    id            UUID         NOT NULL,
    connecteur_id UUID         NOT NULL,
    controle      VARCHAR(50)  NOT NULL,
    evenement     VARCHAR(10)  NOT NULL,
    statut        VARCHAR(20)  NOT NULL CONSTRAINT message_statut_ck CHECK (statut IN ('TRAITE', 'SANS_EFFET', 'EXCEPTION')),
    motif         VARCHAR(100),
    recu_le       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT message_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT message_controle_uk UNIQUE (locataire_id, connecteur_id, controle),
    CONSTRAINT message_connecteur_fk FOREIGN KEY (locataire_id, connecteur_id)
        REFERENCES integration.connecteur (locataire_id, id)
);
CREATE INDEX message_exception_ix ON integration.message (locataire_id, statut, recu_le DESC);
--rollback DROP TABLE integration.message;
--rollback DROP TABLE integration.connecteur;
--rollback DROP SCHEMA integration;

--changeset vinamedic:integration:002-isolation
ALTER TABLE integration.connecteur ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.connecteur FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.connecteur
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE integration.message ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.message FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.message
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA integration TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON integration.connecteur, integration.message TO ${role_application};
--rollback REVOKE ALL ON integration.connecteur, integration.message FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA integration FROM ${role_application};

--changeset vinamedic:integration:003-lot-migration
-- ST-10 (ADR 0023) : rapport de réconciliation de chaque lot de migration rejoué dans la réception ; aucun contenu de message, seulement
-- des volumes, des causes de rejet (codes stables) et des identifiants de contrôle (MSH-10) en échantillon.
CREATE TABLE integration.lot_migration (
    locataire_id UUID          NOT NULL,
    id           UUID          NOT NULL,
    connecteur   VARCHAR(40)   NOT NULL,
    charge_le    TIMESTAMPTZ   NOT NULL,
    traites      INTEGER       NOT NULL,
    sans_effet   INTEGER       NOT NULL,
    doublons     INTEGER       NOT NULL,
    rejetes      INTEGER       NOT NULL,
    causes       JSONB         NOT NULL,
    CONSTRAINT lot_migration_pk PRIMARY KEY (locataire_id, id)
);
CREATE INDEX lot_migration_recent_ix ON integration.lot_migration (locataire_id, charge_le DESC);
ALTER TABLE integration.lot_migration ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.lot_migration FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.lot_migration
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON integration.lot_migration TO ${role_application};
--rollback DROP TABLE integration.lot_migration;
