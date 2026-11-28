--liquibase formatted sql

--changeset vinamedic:microbiologie:001-antibiogramme
-- VM-05 : antibiogrammes reçus des SIL (Softmic), un par isolat d'un résultat de culture, versions en ajout seul (ADR 0043).
-- Aucun organisme ni antibiotique n'est versionné ici (ADR 0005) : organisme = valeur du catalogue des organismes du tenant,
-- antimicrobien = code du référentiel du tenant (VM-01). Aucun contenu de message (ENF-021). Pas de clé étrangère vers les autres
-- modules (laboratoire, patient) : isolation des modules, rattachement vérifié par l'application.
CREATE SCHEMA IF NOT EXISTS microbiologie;
CREATE TABLE microbiologie.antibiogramme (
    locataire_id       UUID        NOT NULL,
    id                 UUID        NOT NULL,
    patient_id         UUID        NOT NULL,
    resultat_id        UUID        NOT NULL,
    systeme_source     VARCHAR(30) NOT NULL,
    identifiant_source VARCHAR(50) NOT NULL,
    numero_isolat      VARCHAR(20) NOT NULL CONSTRAINT antibiogramme_isolat_ck CHECK (numero_isolat ~ '^[A-Za-z0-9._-]{1,20}$'),
    installation_id    UUID        NOT NULL,
    recu_le            TIMESTAMPTZ NOT NULL,
    CONSTRAINT antibiogramme_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT antibiogramme_isolat_uk UNIQUE (locataire_id, resultat_id, numero_isolat)
);
CREATE INDEX antibiogramme_patient_ix ON microbiologie.antibiogramme (locataire_id, patient_id, recu_le DESC, id);
CREATE INDEX antibiogramme_installation_ix ON microbiologie.antibiogramme (locataire_id, installation_id);
CREATE INDEX antibiogramme_origine_ix ON microbiologie.antibiogramme (locataire_id, systeme_source, identifiant_source);
-- Une version par réception qui change le contenu : préliminaire, final, corrigé, ou retrait (isolat que la culture définitive ne
-- déclare plus, sans ligne) ; au plus 50 par antibiogramme.
CREATE TABLE microbiologie.version_antibiogramme (
    locataire_id     UUID        NOT NULL,
    antibiogramme_id UUID        NOT NULL,
    numero           INTEGER     NOT NULL CONSTRAINT version_antibiogramme_numero_ck CHECK (numero BETWEEN 1 AND 50),
    statut           VARCHAR(20) NOT NULL
        CONSTRAINT version_antibiogramme_statut_ck CHECK (statut IN ('PRELIMINAIRE', 'FINAL', 'CORRIGE', 'RETIRE')),
    organisme_id     UUID        NOT NULL,
    type_specimen_id UUID        NOT NULL,
    sejour_id        UUID,
    preleve_le       TIMESTAMP   NOT NULL,
    recu_le          TIMESTAMPTZ NOT NULL,
    CONSTRAINT version_antibiogramme_pk PRIMARY KEY (locataire_id, antibiogramme_id, numero),
    CONSTRAINT version_antibiogramme_fk FOREIGN KEY (locataire_id, antibiogramme_id)
        REFERENCES microbiologie.antibiogramme (locataire_id, id)
);
CREATE INDEX version_antibiogramme_preleve_ix ON microbiologie.version_antibiogramme (locataire_id, preleve_le);
CREATE INDEX version_antibiogramme_specimen_ix ON microbiologie.version_antibiogramme (locataire_id, type_specimen_id, preleve_le);
-- Lignes d'une version, dans l'ordre reçu : interprétation S/I/R (table HL7 0078, ensemble fermé de la norme, ADR 0043).
CREATE TABLE microbiologie.sensibilite (
    locataire_id       UUID        NOT NULL,
    antibiogramme_id   UUID        NOT NULL,
    numero_version     INTEGER     NOT NULL,
    rang               INTEGER     NOT NULL CONSTRAINT sensibilite_rang_ck CHECK (rang BETWEEN 0 AND 199),
    antimicrobien_code VARCHAR(40) NOT NULL,
    interpretation     VARCHAR(1)  NOT NULL CONSTRAINT sensibilite_interpretation_ck CHECK (interpretation IN ('S', 'I', 'R')),
    valeur             VARCHAR(20),
    unite              VARCHAR(20),
    methode            VARCHAR(20),
    CONSTRAINT sensibilite_pk PRIMARY KEY (locataire_id, antibiogramme_id, numero_version, rang),
    CONSTRAINT sensibilite_fk FOREIGN KEY (locataire_id, antibiogramme_id, numero_version)
        REFERENCES microbiologie.version_antibiogramme (locataire_id, antibiogramme_id, numero)
);
-- Au plus une ligne par couple (antimicrobien, méthode) dans une version (CMI et diffusion d'une même molécule : deux lignes).
CREATE UNIQUE INDEX sensibilite_antimicrobien_methode_uk ON microbiologie.sensibilite
    (locataire_id, antibiogramme_id, numero_version, antimicrobien_code, coalesce(methode, ''));
--rollback DROP TABLE microbiologie.sensibilite;
--rollback DROP TABLE microbiologie.version_antibiogramme;
--rollback DROP TABLE microbiologie.antibiogramme;
--rollback DROP SCHEMA microbiologie;

--changeset vinamedic:microbiologie:002-isolation
ALTER TABLE microbiologie.antibiogramme ENABLE ROW LEVEL SECURITY;
ALTER TABLE microbiologie.antibiogramme FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON microbiologie.antibiogramme
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE microbiologie.version_antibiogramme ENABLE ROW LEVEL SECURITY;
ALTER TABLE microbiologie.version_antibiogramme FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON microbiologie.version_antibiogramme
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE microbiologie.sensibilite ENABLE ROW LEVEL SECURITY;
ALTER TABLE microbiologie.sensibilite FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON microbiologie.sensibilite
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA microbiologie TO ${role_application};
-- Ajout seul (ADR 0043) : un antibiogramme reçu est un fait ; aucune mise à jour, aucune suppression accordée.
GRANT SELECT, INSERT ON microbiologie.antibiogramme, microbiologie.version_antibiogramme, microbiologie.sensibilite
    TO ${role_application};
--rollback REVOKE ALL ON microbiologie.antibiogramme, microbiologie.version_antibiogramme, microbiologie.sensibilite FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA microbiologie FROM ${role_application};

--changeset vinamedic:microbiologie:003-ajout-seul splitStatements:false
-- Défense en profondeur (ADR 0041, ADR 0043). Hors portée « plateforme », aucune ligne ne se modifie, ne se supprime ni ne se
-- tronque, même par le propriétaire. La portée « plateforme » sert à la destruction d'un tenant (ADR 0017) ; elle protège contre
-- l'accident, pas contre le propriétaire, qui peut toujours désactiver un déclencheur.
CREATE FUNCTION microbiologie.refuser_reecriture() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    IF current_setting('app.portee', true) = 'plateforme' AND TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RAISE EXCEPTION 'microbiologie : antibiogrammes en ajout seul (% refusé sur %)', TG_OP, TG_TABLE_NAME USING ERRCODE = '42501';
END;
$$;
CREATE FUNCTION microbiologie.refuser_troncature() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'microbiologie : antibiogrammes en ajout seul (TRUNCATE refusé sur %)', TG_TABLE_NAME USING ERRCODE = '42501';
END;
$$;
CREATE TRIGGER antibiogramme_ajout_seul BEFORE UPDATE OR DELETE ON microbiologie.antibiogramme
    FOR EACH ROW EXECUTE FUNCTION microbiologie.refuser_reecriture();
CREATE TRIGGER version_antibiogramme_ajout_seul BEFORE UPDATE OR DELETE ON microbiologie.version_antibiogramme
    FOR EACH ROW EXECUTE FUNCTION microbiologie.refuser_reecriture();
CREATE TRIGGER sensibilite_ajout_seul BEFORE UPDATE OR DELETE ON microbiologie.sensibilite
    FOR EACH ROW EXECUTE FUNCTION microbiologie.refuser_reecriture();
CREATE TRIGGER antibiogramme_sans_troncature BEFORE TRUNCATE ON microbiologie.antibiogramme
    FOR EACH STATEMENT EXECUTE FUNCTION microbiologie.refuser_troncature();
CREATE TRIGGER version_antibiogramme_sans_troncature BEFORE TRUNCATE ON microbiologie.version_antibiogramme
    FOR EACH STATEMENT EXECUTE FUNCTION microbiologie.refuser_troncature();
CREATE TRIGGER sensibilite_sans_troncature BEFORE TRUNCATE ON microbiologie.sensibilite
    FOR EACH STATEMENT EXECUTE FUNCTION microbiologie.refuser_troncature();
--rollback DROP TRIGGER sensibilite_sans_troncature ON microbiologie.sensibilite;
--rollback DROP TRIGGER version_antibiogramme_sans_troncature ON microbiologie.version_antibiogramme;
--rollback DROP TRIGGER antibiogramme_sans_troncature ON microbiologie.antibiogramme;
--rollback DROP TRIGGER sensibilite_ajout_seul ON microbiologie.sensibilite;
--rollback DROP TRIGGER version_antibiogramme_ajout_seul ON microbiologie.version_antibiogramme;
--rollback DROP TRIGGER antibiogramme_ajout_seul ON microbiologie.antibiogramme;
--rollback DROP FUNCTION microbiologie.refuser_troncature();
--rollback DROP FUNCTION microbiologie.refuser_reecriture();

--changeset vinamedic:microbiologie:004-parametres-cumul
-- VM-14 : paramètres de l'antibiogramme cumulé du tenant (seuil minimal d'isolats, types de spécimen de dépistage exclus), versions
-- en ajout seul : la dernière est en vigueur (ADR 0046). Spécimens = valeurs du catalogue des spécimens du laboratoire (aucune clé
-- étrangère inter-modules). Sans version, le seuil CLSI M39 (30) s'applique.
CREATE TABLE microbiologie.parametres_cumul (
    locataire_id        UUID         NOT NULL,
    numero              BIGINT       NOT NULL CONSTRAINT parametres_cumul_numero_ck CHECK (numero >= 1),
    seuil_minimal       INTEGER      NOT NULL CONSTRAINT parametres_cumul_seuil_ck CHECK (seuil_minimal BETWEEN 1 AND 1000),
    specimens_depistage UUID[]       NOT NULL CONSTRAINT parametres_cumul_specimens_ck CHECK (cardinality(specimens_depistage) <= 50),
    auteur              VARCHAR(255) NOT NULL,
    enregistre_le       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_cumul_pk PRIMARY KEY (locataire_id, numero)
);
ALTER TABLE microbiologie.parametres_cumul ENABLE ROW LEVEL SECURITY;
ALTER TABLE microbiologie.parametres_cumul FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON microbiologie.parametres_cumul
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
-- Ajout seul (ADR 0043, ADR 0046) : une définition est une nouvelle version ; aucune mise à jour ni suppression accordée.
GRANT SELECT, INSERT ON microbiologie.parametres_cumul TO ${role_application};
CREATE TRIGGER parametres_cumul_ajout_seul BEFORE UPDATE OR DELETE ON microbiologie.parametres_cumul
    FOR EACH ROW EXECUTE FUNCTION microbiologie.refuser_reecriture();
CREATE TRIGGER parametres_cumul_sans_troncature BEFORE TRUNCATE ON microbiologie.parametres_cumul
    FOR EACH STATEMENT EXECUTE FUNCTION microbiologie.refuser_troncature();
--rollback DROP TABLE microbiologie.parametres_cumul;
