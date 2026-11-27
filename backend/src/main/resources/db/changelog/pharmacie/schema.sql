--liquibase formatted sql

--changeset vinamedic:pharmacie:001-antimicrobien
-- VM-01 : référentiel des antimicrobiens du tenant (EF-02, EF-19, EF-24 ; ADR 0041). Aucune molécule, classe, voie ni unité n'est
-- versionnée ici (ADR 0005) : tout est donnée du tenant. Écritures Spring Data JPA / Hibernate (ADR 0009), lectures en SQL.
-- Révision (version, auteur, instant) des agrégats modifiables : verrou optimiste commun (ADR 0040).
CREATE SCHEMA IF NOT EXISTS pharmacie;
-- Exclusion des chevauchements de périodes : l'égalité sur des UUID dans un index GiST demande btree_gist (extension de confiance).
CREATE EXTENSION IF NOT EXISTS btree_gist;
-- Paramètres du tenant : catalogues du référentiel désignés pour les voies d'administration et les unités de dose.
CREATE TABLE pharmacie.parametres (
    locataire_id        UUID         NOT NULL,
    catalogue_voies_id  UUID,
    catalogue_unites_id UUID,
    version             BIGINT       NOT NULL DEFAULT 0,
    modifie_par         VARCHAR(200),
    modifie_le          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT parametres_pk PRIMARY KEY (locataire_id)
);
-- Libellés dans les langues du produit (fr-CA obligatoire, en-CA facultatif).
CREATE TABLE pharmacie.antimicrobien (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    code         VARCHAR(40)  NOT NULL,
    libelle_fr   VARCHAR(120) NOT NULL,
    libelle_en   VARCHAR(120),
    abreviation  VARCHAR(20)  NOT NULL,
    code_atc     VARCHAR(7)   NOT NULL CONSTRAINT antimicrobien_atc_ck CHECK (code_atc ~ '^[A-Z][0-9]{2}[A-Z]{2}[0-9]{2}$'),
    version      BIGINT       NOT NULL DEFAULT 0,
    modifie_par  VARCHAR(200),
    modifie_le   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT antimicrobien_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT antimicrobien_code_uk UNIQUE (locataire_id, code)
);
-- DDD de référence par voie et date d'effet : une révision de l'OMS est une nouvelle ligne, jamais une mise à jour (EF-19).
CREATE TABLE pharmacie.ddd_reference (
    locataire_id     UUID          NOT NULL,
    antimicrobien_id UUID          NOT NULL,
    voie             VARCHAR(40)   NOT NULL,
    effet_du         DATE          NOT NULL,
    quantite         NUMERIC(11,4) NOT NULL CONSTRAINT ddd_quantite_ck CHECK (quantite > 0),
    unite            VARCHAR(40)   NOT NULL,
    CONSTRAINT ddd_reference_pk PRIMARY KEY (locataire_id, antimicrobien_id, voie, effet_du),
    CONSTRAINT ddd_reference_fk FOREIGN KEY (locataire_id, antimicrobien_id)
        REFERENCES pharmacie.antimicrobien (locataire_id, id)
);
-- Périodes « sous surveillance » : début inclus, fin exclue et postérieure au début (NULL = en cours), jamais effacées, jamais
-- chevauchantes (EF-24).
CREATE TABLE pharmacie.periode_surveillance (
    locataire_id     UUID NOT NULL,
    antimicrobien_id UUID NOT NULL,
    debut            DATE NOT NULL,
    fin              DATE,
    CONSTRAINT periode_surveillance_pk PRIMARY KEY (locataire_id, antimicrobien_id, debut),
    CONSTRAINT periode_surveillance_ck CHECK (fin IS NULL OR fin > debut),
    CONSTRAINT periode_surveillance_fk FOREIGN KEY (locataire_id, antimicrobien_id)
        REFERENCES pharmacie.antimicrobien (locataire_id, id),
    CONSTRAINT periode_surveillance_sans_chevauchement EXCLUDE USING gist
        (locataire_id WITH =, antimicrobien_id WITH =, daterange(debut, fin) WITH &&)
);
-- Au plus une période en cours par antimicrobien, même sous écritures concurrentes.
CREATE UNIQUE INDEX periode_surveillance_en_cours_uk ON pharmacie.periode_surveillance (locataire_id, antimicrobien_id)
    WHERE fin IS NULL;
--rollback DROP TABLE pharmacie.periode_surveillance;
--rollback DROP TABLE pharmacie.ddd_reference;
--rollback DROP TABLE pharmacie.antimicrobien;
--rollback DROP TABLE pharmacie.parametres;
--rollback DROP SCHEMA pharmacie;

--changeset vinamedic:pharmacie:002-isolation
ALTER TABLE pharmacie.parametres ENABLE ROW LEVEL SECURITY;
ALTER TABLE pharmacie.parametres FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pharmacie.parametres
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pharmacie.antimicrobien ENABLE ROW LEVEL SECURITY;
ALTER TABLE pharmacie.antimicrobien FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pharmacie.antimicrobien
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
GRANT SELECT, INSERT, UPDATE ON pharmacie.parametres TO ${role_application};
-- Le code (et le tenant, l'identifiant) d'un antimicrobien ne se modifie jamais : mise à jour limitée aux colonnes modifiables.
GRANT SELECT, INSERT ON pharmacie.antimicrobien TO ${role_application};
GRANT UPDATE (libelle_fr, libelle_en, abreviation, code_atc, version, modifie_par, modifie_le) ON pharmacie.antimicrobien
    TO ${role_application};
-- Historique en ajout seul (ADR 0041) : aucune suppression ; une DDD ne se modifie jamais ; seule la fin d'une période se pose.
GRANT SELECT, INSERT ON pharmacie.ddd_reference, pharmacie.periode_surveillance TO ${role_application};
GRANT UPDATE (fin) ON pharmacie.periode_surveillance TO ${role_application};
--rollback REVOKE ALL ON pharmacie.parametres, pharmacie.antimicrobien, pharmacie.ddd_reference, pharmacie.periode_surveillance FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA pharmacie FROM ${role_application};

--changeset vinamedic:pharmacie:003-historique-immuable splitStatements:false
-- Défense en profondeur (ADR 0041). Hors portée « plateforme », l'historique ne se supprime, ne se tronque ni ne se réécrit, même par
-- le propriétaire ; une DDD ou une période n'est insérée qu'à partir d'aujourd'hui, et la fin d'une période en cours ne se pose
-- qu'une fois, à aujourd'hui ou plus tard. « Aujourd'hui » : fuseau de la plateforme (vinamedic.fuseau-horaire, America/Toronto),
-- celui de l'horloge de l'application. La portée « plateforme » sert à l'amorçage (données d'exemple) et à la destruction d'un
-- tenant (ADR 0017) ; elle protège contre l'accident, pas contre le propriétaire, qui peut toujours désactiver un déclencheur.
CREATE FUNCTION pharmacie.refuser_reecriture_historique() RETURNS trigger
    LANGUAGE plpgsql AS $$
DECLARE
    v_aujourdhui DATE := (now() AT TIME ZONE 'America/Toronto')::date;
BEGIN
    IF current_setting('app.portee', true) = 'plateforme' THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;
        RETURN NEW;
    END IF;
    IF TG_OP = 'DELETE' THEN
        RAISE EXCEPTION 'pharmacie : historique en ajout seul (DELETE refusé sur %)', TG_TABLE_NAME USING ERRCODE = '42501';
    END IF;
    -- Branches séparées : PL/pgSQL n'évalue pas « AND » en court-circuit, et chaque table a ses propres colonnes.
    IF TG_TABLE_NAME = 'ddd_reference' THEN
        IF TG_OP = 'INSERT' AND NEW.effet_du >= v_aujourdhui THEN
            RETURN NEW;
        END IF;
    ELSIF TG_OP = 'INSERT' THEN
        IF NEW.debut >= v_aujourdhui THEN
            RETURN NEW;
        END IF;
    ELSIF OLD.fin IS NULL AND NEW.fin IS NOT NULL AND NEW.fin >= v_aujourdhui AND NEW.locataire_id = OLD.locataire_id
            AND NEW.antimicrobien_id = OLD.antimicrobien_id AND NEW.debut = OLD.debut THEN
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'pharmacie : historique en ajout seul (% refusé sur %)', TG_OP, TG_TABLE_NAME USING ERRCODE = '42501';
END;
$$;
CREATE FUNCTION pharmacie.refuser_troncature_historique() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'pharmacie : historique en ajout seul (TRUNCATE refusé sur %)', TG_TABLE_NAME USING ERRCODE = '42501';
END;
$$;
CREATE TRIGGER ddd_reference_ajout_seul BEFORE INSERT OR UPDATE OR DELETE ON pharmacie.ddd_reference
    FOR EACH ROW EXECUTE FUNCTION pharmacie.refuser_reecriture_historique();
CREATE TRIGGER periode_surveillance_ajout_seul BEFORE INSERT OR UPDATE OR DELETE ON pharmacie.periode_surveillance
    FOR EACH ROW EXECUTE FUNCTION pharmacie.refuser_reecriture_historique();
CREATE TRIGGER ddd_reference_sans_troncature BEFORE TRUNCATE ON pharmacie.ddd_reference
    FOR EACH STATEMENT EXECUTE FUNCTION pharmacie.refuser_troncature_historique();
CREATE TRIGGER periode_surveillance_sans_troncature BEFORE TRUNCATE ON pharmacie.periode_surveillance
    FOR EACH STATEMENT EXECUTE FUNCTION pharmacie.refuser_troncature_historique();
--rollback DROP TRIGGER periode_surveillance_sans_troncature ON pharmacie.periode_surveillance;
--rollback DROP TRIGGER ddd_reference_sans_troncature ON pharmacie.ddd_reference;
--rollback DROP TRIGGER periode_surveillance_ajout_seul ON pharmacie.periode_surveillance;
--rollback DROP TRIGGER ddd_reference_ajout_seul ON pharmacie.ddd_reference;
--rollback DROP FUNCTION pharmacie.refuser_troncature_historique();
--rollback DROP FUNCTION pharmacie.refuser_reecriture_historique();
