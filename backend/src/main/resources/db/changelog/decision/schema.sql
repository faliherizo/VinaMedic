--liquibase formatted sql

--changeset vinamedic:decision:001-regles-alertes
-- VM-10 : règles de dépistage versionnées et alertes (EF-10, EF-11, EF-19, EF-23, EF-29 ; ADR 0048). Aucune règle, aucun seuil,
-- aucune priorité n'est versionné ici (ADR 0005) : tout est donnée du tenant ; seul le type de stratégie est un code fermé.
-- Écritures Spring Data JPA / Hibernate (ADR 0009), lectures en SQL. Révision des agrégats modifiables : ADR 0040.
CREATE SCHEMA IF NOT EXISTS decision;
CREATE TABLE decision.regle (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    code         VARCHAR(40)  NOT NULL,
    libelle_fr   VARCHAR(120) NOT NULL,
    libelle_en   VARCHAR(120),
    version      BIGINT       NOT NULL DEFAULT 0,
    modifie_par  VARCHAR(200),
    modifie_le   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT regle_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT regle_code_uk UNIQUE (locataire_id, code)
);
-- Versions en ajout seul (ADR 0041) : le contenu ne change jamais ; seul le statut passe, une fois, du brouillon à une décision.
CREATE TABLE decision.version_regle (
    locataire_id           UUID         NOT NULL,
    regle_id               UUID         NOT NULL,
    numero                 INTEGER      NOT NULL CONSTRAINT version_regle_numero_ck CHECK (numero BETWEEN 1 AND 100),
    strategie              VARCHAR(40)  NOT NULL,
    parametres             JSONB        NOT NULL,
    priorite_code          VARCHAR(40)  NOT NULL,
    effet_du               DATE         NOT NULL,
    suggestion_fr          VARCHAR(500) NOT NULL,
    suggestion_en          VARCHAR(500),
    delai_rearmement_jours INTEGER      NOT NULL CONSTRAINT version_regle_delai_ck CHECK (delai_rearmement_jours BETWEEN 0 AND 365),
    est_active             BOOLEAN      NOT NULL,
    redige_par             VARCHAR(200) NOT NULL,
    redige_le              TIMESTAMPTZ  NOT NULL,
    statut                 VARCHAR(20)  NOT NULL
        CONSTRAINT version_regle_statut_ck CHECK (statut IN ('BROUILLON', 'APPROUVEE', 'REFUSEE')),
    decide_par             VARCHAR(200),
    decide_le              TIMESTAMPTZ,
    motif_refus            VARCHAR(500),
    CONSTRAINT version_regle_pk PRIMARY KEY (locataire_id, regle_id, numero),
    CONSTRAINT version_regle_fk FOREIGN KEY (locataire_id, regle_id) REFERENCES decision.regle (locataire_id, id),
    CONSTRAINT version_regle_decision_ck CHECK ((statut = 'BROUILLON') = (decide_par IS NULL AND decide_le IS NULL)),
    CONSTRAINT version_regle_motif_ck CHECK ((statut = 'REFUSEE') = (motif_refus IS NOT NULL))
);
-- Un seul brouillon à la fois par règle, même sous rédactions concurrentes.
CREATE UNIQUE INDEX version_regle_brouillon_uk ON decision.version_regle (locataire_id, regle_id) WHERE statut = 'BROUILLON';
CREATE TABLE decision.alerte (
    locataire_id    UUID         NOT NULL,
    id              UUID         NOT NULL,
    patient_id      UUID         NOT NULL,
    regle_id        UUID         NOT NULL,
    version_regle   INTEGER      NOT NULL,
    strategie       VARCHAR(40)  NOT NULL,
    nature          VARCHAR(20)  NOT NULL CONSTRAINT alerte_nature_ck CHECK (nature IN ('ALERTE', 'AVERTISSEMENT')),
    priorite_code   VARCHAR(40)  NOT NULL,
    priorite_rang   INTEGER      NOT NULL,
    etat            VARCHAR(20)  NOT NULL
        CONSTRAINT alerte_etat_ck CHECK (etat IN ('NOUVELLE', 'VUE', 'REPORTEE', 'TRAITEE', 'IMPERTINENTE')),
    reportee_au     DATE,
    motif_code      VARCHAR(80)  NOT NULL,
    motif_arguments JSONB        NOT NULL,
    suggestion_fr   VARCHAR(500) NOT NULL,
    suggestion_en   VARCHAR(500),
    nouvelle_du     DATE         NOT NULL,
    close_du        DATE,
    emise_le        TIMESTAMPTZ  NOT NULL,
    constate_le     TIMESTAMPTZ  NOT NULL,
    version         BIGINT       NOT NULL DEFAULT 0,
    modifie_par     VARCHAR(200),
    modifie_le      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT alerte_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT alerte_regle_fk FOREIGN KEY (locataire_id, regle_id) REFERENCES decision.regle (locataire_id, id),
    CONSTRAINT alerte_report_ck CHECK ((etat = 'REPORTEE') = (reportee_au IS NOT NULL)),
    CONSTRAINT alerte_cloture_ck CHECK ((etat IN ('TRAITEE', 'IMPERTINENTE')) = (close_du IS NOT NULL))
);
-- Dédoublonnage (EF-11) : au plus une alerte ouverte par usager × règle ; second rideau du verrou consultatif (ADR 0048).
CREATE UNIQUE INDEX alerte_ouverte_uk ON decision.alerte (locataire_id, patient_id, regle_id)
    WHERE etat IN ('NOUVELLE', 'VUE', 'REPORTEE');
CREATE INDEX alerte_liste_ix ON decision.alerte (locataire_id, priorite_rang, constate_le DESC, id);
CREATE INDEX alerte_patient_ix ON decision.alerte (locataire_id, patient_id, priorite_rang);
CREATE INDEX alerte_report_ix ON decision.alerte (locataire_id, reportee_au) WHERE etat = 'REPORTEE';
CREATE INDEX alerte_cloture_ix ON decision.alerte (locataire_id, patient_id, regle_id, close_du DESC) WHERE close_du IS NOT NULL;
-- Historique d'une alerte en ajout seul : nouvelle, vue, reportée, réarmée, close.
CREATE TABLE decision.historique_alerte (
    locataire_id UUID         NOT NULL,
    alerte_id    UUID         NOT NULL,
    rang         INTEGER      NOT NULL,
    etat         VARCHAR(20)  NOT NULL,
    le           TIMESTAMPTZ  NOT NULL,
    par          VARCHAR(200),
    reportee_au  DATE,
    motif        VARCHAR(500),
    CONSTRAINT historique_alerte_pk PRIMARY KEY (locataire_id, alerte_id, rang),
    CONSTRAINT historique_alerte_fk FOREIGN KEY (locataire_id, alerte_id) REFERENCES decision.alerte (locataire_id, id)
);
-- Usagers suivis par le passage quotidien : jour de la dernière donnée évaluée.
CREATE TABLE decision.usager_suivi (
    locataire_id UUID NOT NULL,
    patient_id   UUID NOT NULL,
    dernier_jour DATE NOT NULL,
    CONSTRAINT usager_suivi_pk PRIMARY KEY (locataire_id, patient_id)
);
CREATE INDEX usager_suivi_jour_ix ON decision.usager_suivi (locataire_id, dernier_jour);
--rollback DROP TABLE decision.usager_suivi;
--rollback DROP TABLE decision.historique_alerte;
--rollback DROP TABLE decision.alerte;
--rollback DROP TABLE decision.version_regle;
--rollback DROP TABLE decision.regle;
--rollback DROP SCHEMA decision;

--changeset vinamedic:decision:002-isolation
ALTER TABLE decision.regle ENABLE ROW LEVEL SECURITY;
ALTER TABLE decision.regle FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON decision.regle
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE decision.version_regle ENABLE ROW LEVEL SECURITY;
ALTER TABLE decision.version_regle FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON decision.version_regle
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE decision.alerte ENABLE ROW LEVEL SECURITY;
ALTER TABLE decision.alerte FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON decision.alerte
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE decision.historique_alerte ENABLE ROW LEVEL SECURITY;
ALTER TABLE decision.historique_alerte FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON decision.historique_alerte
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE decision.usager_suivi ENABLE ROW LEVEL SECURITY;
ALTER TABLE decision.usager_suivi FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON decision.usager_suivi
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA decision TO ${role_application};
-- Le code, le tenant et l'identifiant d'une règle ne changent jamais : seule sa révision se met à jour.
GRANT SELECT, INSERT ON decision.regle TO ${role_application};
GRANT UPDATE (version, modifie_par, modifie_le) ON decision.regle TO ${role_application};
-- Une version ne change que par sa décision (ADR 0041) ; le déclencheur 003 n'admet que le passage depuis un brouillon.
GRANT SELECT, INSERT ON decision.version_regle TO ${role_application};
GRANT UPDATE (statut, decide_par, decide_le, motif_refus) ON decision.version_regle TO ${role_application};
-- L'usager, la règle, l'identifiant et l'émission d'une alerte ne changent jamais.
GRANT SELECT, INSERT ON decision.alerte TO ${role_application};
GRANT UPDATE (version_regle, strategie, nature, priorite_code, priorite_rang, etat, reportee_au, motif_code, motif_arguments,
              suggestion_fr, suggestion_en, nouvelle_du, close_du, constate_le, version, modifie_par, modifie_le)
    ON decision.alerte TO ${role_application};
GRANT SELECT, INSERT ON decision.historique_alerte TO ${role_application};
GRANT SELECT, INSERT ON decision.usager_suivi TO ${role_application};
GRANT UPDATE (dernier_jour) ON decision.usager_suivi TO ${role_application};
--rollback REVOKE ALL ON decision.regle, decision.version_regle, decision.alerte, decision.historique_alerte, decision.usager_suivi FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA decision FROM ${role_application};

--changeset vinamedic:decision:003-ajout-seul splitStatements:false
-- Défense en profondeur (ADR 0041). Hors portée « plateforme » (amorçage, destruction d'un tenant, ADR 0017) : rien ne se
-- supprime ni ne se tronque, même par le propriétaire ; l'historique d'une alerte ne se réécrit pas ; une version ne passe
-- qu'une fois d'un brouillon à une décision, sans que son contenu change.
CREATE FUNCTION decision.refuser_reecriture() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    IF current_setting('app.portee', true) = 'plateforme' THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;
        RETURN NEW;
    END IF;
    IF TG_OP = 'UPDATE' AND TG_TABLE_NAME = 'version_regle' THEN
        IF OLD.statut = 'BROUILLON' AND NEW.statut IN ('APPROUVEE', 'REFUSEE')
                AND ROW(NEW.locataire_id, NEW.regle_id, NEW.numero, NEW.strategie, NEW.parametres, NEW.priorite_code, NEW.effet_du,
                        NEW.suggestion_fr, NEW.suggestion_en, NEW.delai_rearmement_jours, NEW.est_active, NEW.redige_par,
                        NEW.redige_le)
                    IS NOT DISTINCT FROM ROW(OLD.locataire_id, OLD.regle_id, OLD.numero, OLD.strategie, OLD.parametres,
                        OLD.priorite_code, OLD.effet_du, OLD.suggestion_fr, OLD.suggestion_en, OLD.delai_rearmement_jours,
                        OLD.est_active, OLD.redige_par, OLD.redige_le) THEN
            RETURN NEW;
        END IF;
    END IF;
    RAISE EXCEPTION 'decision : historique en ajout seul (% refusé sur %)', TG_OP, TG_TABLE_NAME USING ERRCODE = '42501';
END;
$$;
CREATE FUNCTION decision.refuser_troncature() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'decision : historique en ajout seul (TRUNCATE refusé sur %)', TG_TABLE_NAME USING ERRCODE = '42501';
END;
$$;
CREATE TRIGGER version_regle_ajout_seul BEFORE UPDATE OR DELETE ON decision.version_regle
    FOR EACH ROW EXECUTE FUNCTION decision.refuser_reecriture();
CREATE TRIGGER historique_alerte_ajout_seul BEFORE UPDATE OR DELETE ON decision.historique_alerte
    FOR EACH ROW EXECUTE FUNCTION decision.refuser_reecriture();
CREATE TRIGGER regle_sans_suppression BEFORE DELETE ON decision.regle
    FOR EACH ROW EXECUTE FUNCTION decision.refuser_reecriture();
CREATE TRIGGER alerte_sans_suppression BEFORE DELETE ON decision.alerte
    FOR EACH ROW EXECUTE FUNCTION decision.refuser_reecriture();
CREATE TRIGGER regle_sans_troncature BEFORE TRUNCATE ON decision.regle
    FOR EACH STATEMENT EXECUTE FUNCTION decision.refuser_troncature();
CREATE TRIGGER version_regle_sans_troncature BEFORE TRUNCATE ON decision.version_regle
    FOR EACH STATEMENT EXECUTE FUNCTION decision.refuser_troncature();
CREATE TRIGGER alerte_sans_troncature BEFORE TRUNCATE ON decision.alerte
    FOR EACH STATEMENT EXECUTE FUNCTION decision.refuser_troncature();
CREATE TRIGGER historique_alerte_sans_troncature BEFORE TRUNCATE ON decision.historique_alerte
    FOR EACH STATEMENT EXECUTE FUNCTION decision.refuser_troncature();
--rollback DROP TRIGGER historique_alerte_sans_troncature ON decision.historique_alerte;
--rollback DROP TRIGGER alerte_sans_troncature ON decision.alerte;
--rollback DROP TRIGGER version_regle_sans_troncature ON decision.version_regle;
--rollback DROP TRIGGER regle_sans_troncature ON decision.regle;
--rollback DROP TRIGGER alerte_sans_suppression ON decision.alerte;
--rollback DROP TRIGGER regle_sans_suppression ON decision.regle;
--rollback DROP TRIGGER historique_alerte_ajout_seul ON decision.historique_alerte;
--rollback DROP TRIGGER version_regle_ajout_seul ON decision.version_regle;
--rollback DROP FUNCTION decision.refuser_troncature();
--rollback DROP FUNCTION decision.refuser_reecriture();

--changeset vinamedic:decision:004-boite-depistage
-- ADR 0048 (révisé) : boîte d'envoi transactionnelle du dépistage. L'usager à dépister est inscrit dans la transaction de la
-- réception (une réception annulée n'inscrit rien, l'accusé HL7 n'attend pas l'évaluation) ; un traitement planifié le consomme,
-- chaque usager dans sa transaction. Une ligne par usager : une réinscription avance la séquence et remet les essais à zéro.
-- Ce n'est pas un historique : une ligne se retire quand l'usager est dépisté.
CREATE TABLE decision.usager_a_depister (
    locataire_id    UUID        NOT NULL,
    patient_id      UUID        NOT NULL,
    cause           VARCHAR(40) NOT NULL,
    inscrit_le      TIMESTAMPTZ NOT NULL,
    sequence        BIGINT      NOT NULL DEFAULT 1,
    essais          INTEGER     NOT NULL DEFAULT 0 CONSTRAINT usager_a_depister_essais_ck CHECK (essais >= 0),
    prochain_essai  TIMESTAMPTZ NOT NULL,
    reserve_jusqua  TIMESTAMPTZ,
    derniere_erreur VARCHAR(80),
    CONSTRAINT usager_a_depister_pk PRIMARY KEY (locataire_id, patient_id)
);
CREATE INDEX usager_a_depister_du_ix ON decision.usager_a_depister (locataire_id, prochain_essai, patient_id);
ALTER TABLE decision.usager_a_depister ENABLE ROW LEVEL SECURITY;
ALTER TABLE decision.usager_a_depister FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON decision.usager_a_depister
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, DELETE ON decision.usager_a_depister TO ${role_application};
GRANT UPDATE (cause, inscrit_le, sequence, essais, prochain_essai, reserve_jusqua, derniere_erreur)
    ON decision.usager_a_depister TO ${role_application};
--rollback DROP TABLE decision.usager_a_depister;

--changeset vinamedic:decision:005-index-filtres-alertes
-- Filtres de la liste de travail (VM-10) : par état, puis dans l'ordre de la liste ; nouvelles du jour par leur jour.
CREATE INDEX alerte_etat_ix ON decision.alerte (locataire_id, etat, priorite_rang, constate_le DESC, id);
CREATE INDEX alerte_priorite_ix ON decision.alerte (locataire_id, priorite_code, priorite_rang, constate_le DESC, id);
CREATE INDEX alerte_nouvelle_ix ON decision.alerte (locataire_id, nouvelle_du) WHERE etat = 'NOUVELLE';
--rollback DROP INDEX decision.alerte_nouvelle_ix;
--rollback DROP INDEX decision.alerte_priorite_ix;
--rollback DROP INDEX decision.alerte_etat_ix;
