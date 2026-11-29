--liquibase formatted sql

--changeset vinamedic:decision:vm11-001-chirurgie
-- VM-11 : cas chirurgicaux dont l'antibioprophylaxie est jugée (EF-28, ADR 0051). Aucune interface du Bordereau ne transmet
-- l'heure d'incision : le cas est saisi (source SAISIE) ; un connecteur futur ajoutera sa valeur de source. Heures locales de
-- l'établissement (TIMESTAMP, comme pharmacie.administration.administree_le de VM-04). Faits immuables ; seule une annulation motivée, unique,
-- change une ligne (révision ADR 0040).
CREATE TABLE decision.chirurgie (
    locataire_id     UUID         NOT NULL,
    id               UUID         NOT NULL,
    patient_id       UUID         NOT NULL,
    type_code        VARCHAR(40)  NOT NULL,
    incision_le      TIMESTAMP    NOT NULL,
    fin_le           TIMESTAMP    NOT NULL,
    source           VARCHAR(20)  NOT NULL CONSTRAINT chirurgie_source_ck CHECK (source IN ('SAISIE')),
    saisie_par       VARCHAR(200) NOT NULL,
    saisie_le        TIMESTAMPTZ  NOT NULL,
    annulee_le       TIMESTAMPTZ,
    annulee_par      VARCHAR(200),
    motif_annulation VARCHAR(500),
    version          BIGINT       NOT NULL DEFAULT 0,
    modifie_par      VARCHAR(200),
    modifie_le       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT chirurgie_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT chirurgie_duree_ck CHECK (fin_le > incision_le AND fin_le <= incision_le + INTERVAL '24 hours'),
    CONSTRAINT chirurgie_annulation_ck CHECK ((annulee_le IS NULL) = (annulee_par IS NULL)
        AND (annulee_le IS NULL) = (motif_annulation IS NULL))
);
CREATE INDEX chirurgie_patient_ix ON decision.chirurgie (locataire_id, patient_id, incision_le DESC, id);
CREATE INDEX chirurgie_incision_ix ON decision.chirurgie (locataire_id, incision_le, id);
ALTER TABLE decision.chirurgie ENABLE ROW LEVEL SECURITY;
ALTER TABLE decision.chirurgie FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON decision.chirurgie
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON decision.chirurgie TO ${role_application};
GRANT UPDATE (annulee_le, annulee_par, motif_annulation, version, modifie_par, modifie_le) ON decision.chirurgie
    TO ${role_application};
--rollback DROP TABLE decision.chirurgie;

--changeset vinamedic:decision:vm11-002-chirurgie-ajout-seul splitStatements:false
-- Défense en profondeur (ADR 0041) : hors portée « plateforme » (destruction d'un tenant, ADR 0017), un cas ne se supprime ni
-- ne se tronque, et ne change que par son annulation, une seule fois, sans toucher aux faits saisis.
CREATE FUNCTION decision.proteger_chirurgie() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    IF current_setting('app.portee', true) = 'plateforme' THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;
        RETURN NEW;
    END IF;
    IF TG_OP = 'UPDATE' AND OLD.annulee_le IS NULL AND NEW.annulee_le IS NOT NULL
            AND ROW(NEW.locataire_id, NEW.id, NEW.patient_id, NEW.type_code, NEW.incision_le, NEW.fin_le, NEW.source,
                    NEW.saisie_par, NEW.saisie_le)
                IS NOT DISTINCT FROM ROW(OLD.locataire_id, OLD.id, OLD.patient_id, OLD.type_code, OLD.incision_le, OLD.fin_le,
                    OLD.source, OLD.saisie_par, OLD.saisie_le) THEN
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'decision : cas chirurgical immuable (% refusé)', TG_OP USING ERRCODE = '42501';
END;
$$;
CREATE TRIGGER chirurgie_ajout_seul BEFORE UPDATE OR DELETE ON decision.chirurgie
    FOR EACH ROW EXECUTE FUNCTION decision.proteger_chirurgie();
CREATE TRIGGER chirurgie_sans_troncature BEFORE TRUNCATE ON decision.chirurgie
    FOR EACH STATEMENT EXECUTE FUNCTION decision.refuser_troncature();
--rollback DROP TRIGGER chirurgie_sans_troncature ON decision.chirurgie;
--rollback DROP TRIGGER chirurgie_ajout_seul ON decision.chirurgie;
--rollback DROP FUNCTION decision.proteger_chirurgie();
