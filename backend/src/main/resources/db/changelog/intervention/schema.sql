--liquibase formatted sql

--changeset vinamedic:intervention:001-interventions
-- VM-12 : interventions et leur historique en ajout seul (EF-13 ; ADR 0052). Aucun type ni résultat versionné ici (ADR 0005) :
-- ce sont des valeurs des catalogues que le tenant désigne. L'historique (entree) fait foi ; les colonnes d'état de
-- l'intervention n'en sont que la projection, réécrite par l'écriture conditionnelle qui ajoute une entrée (ADR 0040).
CREATE SCHEMA IF NOT EXISTS intervention;
CREATE TABLE intervention.intervention (
    locataire_id    UUID          NOT NULL,
    id              UUID          NOT NULL,
    patient_id      UUID          NOT NULL,
    alerte_id       UUID,
    du              DATE          NOT NULL,
    type_code       VARCHAR(40)   NOT NULL,
    resultat_code   VARCHAR(40),
    recommandation  VARCHAR(2000) NOT NULL,
    dernier_suivi_du DATE,
    entrees         INTEGER       NOT NULL CONSTRAINT intervention_entrees_ck CHECK (entrees BETWEEN 1 AND 100),
    consignee_le    TIMESTAMPTZ   NOT NULL,
    consignee_par   VARCHAR(200)  NOT NULL,
    version         BIGINT        NOT NULL DEFAULT 0,
    modifie_par     VARCHAR(200),
    modifie_le      TIMESTAMPTZ   NOT NULL,
    CONSTRAINT intervention_pk PRIMARY KEY (locataire_id, id)
);
-- Une intervention par alerte (MCD : ALERTE ||--o| INTERVENTION) : second rideau de la clôture de l'alerte.
CREATE UNIQUE INDEX intervention_alerte_uk ON intervention.intervention (locataire_id, alerte_id) WHERE alerte_id IS NOT NULL;
CREATE INDEX intervention_liste_ix ON intervention.intervention (locataire_id, consignee_le DESC, id);
CREATE INDEX intervention_patient_ix ON intervention.intervention (locataire_id, patient_id, consignee_le DESC, id);
CREATE INDEX intervention_type_ix ON intervention.intervention (locataire_id, type_code, consignee_le DESC, id);
CREATE INDEX intervention_resultat_ix ON intervention.intervention (locataire_id, resultat_code, consignee_le DESC, id);
CREATE INDEX intervention_archivage_ix ON intervention.intervention (locataire_id, modifie_le);
CREATE TABLE intervention.entree (
    locataire_id    UUID          NOT NULL,
    intervention_id UUID          NOT NULL,
    rang            INTEGER       NOT NULL CONSTRAINT entree_rang_ck CHECK (rang BETWEEN 1 AND 100),
    nature          VARCHAR(20)   NOT NULL CONSTRAINT entree_nature_ck CHECK (nature IN ('CONSIGNATION', 'SUIVI', 'CORRECTION')),
    datee           DATE          NOT NULL,
    le              TIMESTAMPTZ   NOT NULL,
    par             VARCHAR(200)  NOT NULL,
    type_code       VARCHAR(40),
    resultat_code   VARCHAR(40),
    texte           VARCHAR(2000),
    motif           VARCHAR(500),
    CONSTRAINT entree_pk PRIMARY KEY (locataire_id, intervention_id, rang),
    CONSTRAINT entree_intervention_fk FOREIGN KEY (locataire_id, intervention_id)
        REFERENCES intervention.intervention (locataire_id, id),
    CONSTRAINT entree_consignation_ck CHECK ((nature = 'CONSIGNATION') = (rang = 1)),
    CONSTRAINT entree_valeurs_ck CHECK (nature <> 'CONSIGNATION' OR (type_code IS NOT NULL AND texte IS NOT NULL)),
    CONSTRAINT entree_suivi_ck CHECK (nature <> 'SUIVI' OR (texte IS NOT NULL AND type_code IS NULL)),
    CONSTRAINT entree_motif_ck CHECK ((nature = 'CORRECTION') = (motif IS NOT NULL)),
    CONSTRAINT entree_correction_ck CHECK (nature <> 'CORRECTION' OR COALESCE(type_code, resultat_code, texte) IS NOT NULL)
);
--rollback DROP TABLE intervention.entree;
--rollback DROP TABLE intervention.intervention;
--rollback DROP SCHEMA intervention;

--changeset vinamedic:intervention:002-isolation
ALTER TABLE intervention.intervention ENABLE ROW LEVEL SECURITY;
ALTER TABLE intervention.intervention FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON intervention.intervention
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE intervention.entree ENABLE ROW LEVEL SECURITY;
ALTER TABLE intervention.entree FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON intervention.entree
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA intervention TO ${role_application};
-- L'usager, l'alerte, le jour et la consignation d'une intervention ne changent jamais : seule la projection de l'historique
-- et la révision se mettent à jour.
GRANT SELECT, INSERT ON intervention.intervention TO ${role_application};
GRANT UPDATE (type_code, resultat_code, recommandation, dernier_suivi_du, entrees, version, modifie_par, modifie_le)
    ON intervention.intervention TO ${role_application};
GRANT SELECT, INSERT ON intervention.entree TO ${role_application};
--rollback REVOKE ALL ON intervention.intervention, intervention.entree FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA intervention FROM ${role_application};

--changeset vinamedic:intervention:003-ajout-seul splitStatements:false
-- Défense en profondeur (ADR 0041, ADR 0052). Hors portée « plateforme » (amorçage, destruction d'un tenant, ADR 0017) et hors
-- archivage de rétention (variable de transaction app.archivage posée par retention.archiver, propriétaire) : une entrée ne se
-- modifie ni ne se supprime, une intervention ne se supprime pas, rien ne se tronque — protection contre l'accident, pas contre
-- le propriétaire, qui peut poser ces variables ou désactiver un déclencheur (ADR 0041, portée) ; une entrée datée
-- après aujourd'hui (fuseau de la plateforme, celui de l'horloge de l'application) est refusée.
CREATE FUNCTION intervention.refuser_reecriture() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    IF current_setting('app.portee', true) = 'plateforme'
            OR (TG_OP = 'DELETE' AND current_setting('app.archivage', true) = 'INTERVENTIONS') THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;
        RETURN NEW;
    END IF;
    IF TG_OP = 'INSERT' THEN
        IF NEW.datee > (now() AT TIME ZONE 'America/Toronto')::date THEN
            RAISE EXCEPTION 'intervention : entrée datée après aujourd''hui' USING ERRCODE = '23514';
        END IF;
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'intervention : historique en ajout seul (% refusé sur %)', TG_OP, TG_TABLE_NAME USING ERRCODE = '42501';
END;
$$;
CREATE FUNCTION intervention.refuser_troncature() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'intervention : historique en ajout seul (TRUNCATE refusé sur %)', TG_TABLE_NAME USING ERRCODE = '42501';
END;
$$;
CREATE TRIGGER entree_ajout_seul BEFORE INSERT OR UPDATE OR DELETE ON intervention.entree
    FOR EACH ROW EXECUTE FUNCTION intervention.refuser_reecriture();
CREATE TRIGGER intervention_sans_suppression BEFORE DELETE ON intervention.intervention
    FOR EACH ROW EXECUTE FUNCTION intervention.refuser_reecriture();
CREATE TRIGGER entree_sans_troncature BEFORE TRUNCATE ON intervention.entree
    FOR EACH STATEMENT EXECUTE FUNCTION intervention.refuser_troncature();
CREATE TRIGGER intervention_sans_troncature BEFORE TRUNCATE ON intervention.intervention
    FOR EACH STATEMENT EXECUTE FUNCTION intervention.refuser_troncature();
--rollback DROP TRIGGER intervention_sans_troncature ON intervention.intervention;
--rollback DROP TRIGGER entree_sans_troncature ON intervention.entree;
--rollback DROP TRIGGER intervention_sans_suppression ON intervention.intervention;
--rollback DROP TRIGGER entree_ajout_seul ON intervention.entree;
--rollback DROP FUNCTION intervention.refuser_troncature();
--rollback DROP FUNCTION intervention.refuser_reecriture();
