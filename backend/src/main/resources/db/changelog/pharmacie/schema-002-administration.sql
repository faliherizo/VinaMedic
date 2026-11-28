--liquibase formatted sql

--changeset vinamedic:pharmacie:004-administration
-- VM-04 : administrations d'antimicrobiens reçues des systèmes sources (EF-25, ADR 0042). Chaque ligne est un fait reçu : jamais
-- modifiée ni effacée ; une correction HL7 (RXA-21 U ou D) est une nouvelle ligne qui clôt celle qu'elle corrige (cloture_id,
-- unique). Usager et séjour sont ceux des modules patient et parcours (sans clé étrangère inter-module, ADR 0001) ; molécule,
-- voie et unité sont déjà traduites dans le référentiel du tenant ; aucun contenu de message n'est conservé ici.
CREATE TABLE pharmacie.administration (
    locataire_id       UUID          NOT NULL,
    id                 UUID          NOT NULL,
    patient_id         UUID          NOT NULL,
    sejour_id          UUID,
    connecteur         VARCHAR(40)   NOT NULL,
    systeme_source     VARCHAR(30)   NOT NULL,
    identifiant_source VARCHAR(60)   NOT NULL,
    controle           VARCHAR(50)   NOT NULL,
    action             VARCHAR(20)   NOT NULL CONSTRAINT administration_action_ck
                                     CHECK (action IN ('AJOUT', 'REMPLACEMENT', 'ANNULATION')),
    cloture_id         UUID,
    antimicrobien_id   UUID          NOT NULL,
    antimicrobien_code VARCHAR(40)   NOT NULL,
    quantite           NUMERIC(11,4) NOT NULL CONSTRAINT administration_quantite_ck CHECK (quantite > 0),
    unite              VARCHAR(40)   NOT NULL,
    voie               VARCHAR(40)   NOT NULL,
    administree_le     TIMESTAMP     NOT NULL,
    jour               DATE          NOT NULL,
    frequence          VARCHAR(20),
    ordonnance_source  VARCHAR(60),
    recue_le           TIMESTAMPTZ   NOT NULL,
    CONSTRAINT administration_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT administration_antimicrobien_fk FOREIGN KEY (locataire_id, antimicrobien_id)
        REFERENCES pharmacie.antimicrobien (locataire_id, id),
    CONSTRAINT administration_cloture_fk FOREIGN KEY (locataire_id, cloture_id)
        REFERENCES pharmacie.administration (locataire_id, id),
    -- Une administration n'est close qu'une fois, même par deux messages concurrents.
    CONSTRAINT administration_cloture_uk UNIQUE (locataire_id, cloture_id),
    -- Seul un ajout ne clôt rien.
    CONSTRAINT administration_cloture_ck CHECK ((action = 'AJOUT') = (cloture_id IS NULL)),
    CONSTRAINT administration_jour_ck CHECK (jour = administree_le::date)
);
-- Liste de l'usager, la plus récente d'abord ; ports publiés par période.
CREATE INDEX administration_patient_ix ON pharmacie.administration (locataire_id, patient_id, administree_le DESC, id DESC);
CREATE INDEX administration_patient_jour_ix ON pharmacie.administration (locataire_id, patient_id, jour);
-- Clé d'une administration chez la source : connecteur récepteur (un par site) et identifiant (ORC-3.1 + RXA-2). Un seul ajout
-- par clé, même sous deux réceptions simultanées (ADR 0042) : un ajout d'une administration annulée est refusé, jamais ressuscité.
CREATE UNIQUE INDEX administration_ajout_uk ON pharmacie.administration (locataire_id, connecteur, identifiant_source)
    WHERE action = 'AJOUT';
-- Corrections : ligne en vigueur d'une administration chez la source.
CREATE INDEX administration_source_ix ON pharmacie.administration (locataire_id, connecteur, identifiant_source);
ALTER TABLE pharmacie.administration ENABLE ROW LEVEL SECURITY;
ALTER TABLE pharmacie.administration FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pharmacie.administration
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
-- Ajout seul : le rôle applicatif lit et insère, rien d'autre.
GRANT SELECT, INSERT ON pharmacie.administration TO ${role_application};
--rollback REVOKE ALL ON pharmacie.administration FROM ${role_application};
--rollback DROP TABLE pharmacie.administration;

--changeset vinamedic:pharmacie:005-administration-immuable splitStatements:false
-- Défense en profondeur (ADR 0041, ADR 0042) : hors portée « plateforme » (amorçage, destruction d'un tenant, ADR 0017), une
-- administration ne se modifie, ne se supprime ni ne se tronque, même par le propriétaire de la base. Une administration est
-- un fait passé : son insertion n'est pas bornée à aujourd'hui.
CREATE FUNCTION pharmacie.refuser_reecriture_administration() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    IF current_setting('app.portee', true) = 'plateforme' THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'pharmacie : administrations en ajout seul (% refusé)', TG_OP USING ERRCODE = '42501';
END;
$$;
CREATE TRIGGER administration_ajout_seul BEFORE UPDATE OR DELETE ON pharmacie.administration
    FOR EACH ROW EXECUTE FUNCTION pharmacie.refuser_reecriture_administration();
CREATE TRIGGER administration_sans_troncature BEFORE TRUNCATE ON pharmacie.administration
    FOR EACH STATEMENT EXECUTE FUNCTION pharmacie.refuser_troncature_historique();
--rollback DROP TRIGGER administration_sans_troncature ON pharmacie.administration;
--rollback DROP TRIGGER administration_ajout_seul ON pharmacie.administration;
--rollback DROP FUNCTION pharmacie.refuser_reecriture_administration();
