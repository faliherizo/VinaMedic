--liquibase formatted sql

--changeset vinamedic:pharmacie:007-reprise-referentiel
-- VM-01-R (ADR 0057) : journal des reprises du référentiel, en ajout seul. Chaque entrée motivée accompagne, dans la même
-- transaction (transaction_id), la réparation de l'historique qu'elle autorise : DDD future annulée, DDD en vigueur corrigée, retrait
-- programmé annulé. L'avant et l'après sont conservés ; rien ne se perd.
CREATE TABLE pharmacie.reprise_referentiel (
    locataire_id     UUID          NOT NULL,
    id               UUID          NOT NULL DEFAULT gen_random_uuid(),
    antimicrobien_id UUID          NOT NULL,
    nature           VARCHAR(30)   NOT NULL CONSTRAINT reprise_nature_ck
        CHECK (nature IN ('ANNULATION_DDD', 'CORRECTION_DDD', 'ANNULATION_RETRAIT')),
    voie             VARCHAR(40),
    date_effet       DATE          NOT NULL,
    quantite_avant   NUMERIC(11,4),
    unite_avant      VARCHAR(40),
    quantite_apres   NUMERIC(11,4),
    unite_apres      VARCHAR(40),
    fin_avant        DATE,
    motif            VARCHAR(500)  NOT NULL CONSTRAINT reprise_motif_ck CHECK (char_length(btrim(motif)) >= 10),
    auteur           VARCHAR(255)  NOT NULL,
    le               TIMESTAMPTZ   NOT NULL,
    transaction_id   xid8          NOT NULL DEFAULT pg_current_xact_id(),
    CONSTRAINT reprise_referentiel_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT reprise_referentiel_fk FOREIGN KEY (locataire_id, antimicrobien_id)
        REFERENCES pharmacie.antimicrobien (locataire_id, id),
    CONSTRAINT reprise_ddd_ck CHECK (nature = 'ANNULATION_RETRAIT'
        OR (voie IS NOT NULL AND quantite_avant IS NOT NULL AND unite_avant IS NOT NULL)),
    CONSTRAINT reprise_correction_ck CHECK (nature <> 'CORRECTION_DDD' OR (quantite_apres > 0 AND unite_apres IS NOT NULL)),
    CONSTRAINT reprise_retrait_ck CHECK (nature <> 'ANNULATION_RETRAIT' OR (voie IS NULL AND fin_avant IS NOT NULL))
);
CREATE INDEX reprise_referentiel_antimicrobien_ix ON pharmacie.reprise_referentiel (locataire_id, antimicrobien_id, le DESC);
ALTER TABLE pharmacie.reprise_referentiel ENABLE ROW LEVEL SECURITY;
ALTER TABLE pharmacie.reprise_referentiel FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pharmacie.reprise_referentiel
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON pharmacie.reprise_referentiel TO ${role_application};
-- Une réparation de l'historique n'est permise qu'accompagnée de son entrée motivée (déclencheur ci-dessous) : sans elle, refus.
GRANT DELETE, UPDATE (quantite, unite) ON pharmacie.ddd_reference TO ${role_application};
--rollback REVOKE DELETE, UPDATE (quantite, unite) ON pharmacie.ddd_reference FROM ${role_application};
--rollback DROP TABLE pharmacie.reprise_referentiel;

--changeset vinamedic:pharmacie:008-reprise-declencheurs splitStatements:false
-- Défense en profondeur (ADR 0041 complété par l'ADR 0057). Hors portée « plateforme » :
-- - le journal des reprises ne se modifie, ne se supprime ni ne se tronque ;
-- - une DDD ne se supprime que si elle n'a pas encore pris effet et qu'une annulation de la même transaction la désigne ;
-- - une DDD ne se réécrit (quantité, unité) que si elle est en vigueur et qu'une correction de la même transaction porte ces valeurs ;
-- - la fin d'une période ne s'efface que si elle est future et qu'une annulation de retrait de la même transaction la désigne ;
-- - tout le reste suit la règle de l'ADR 0041 (insertion à partir d'aujourd'hui, fin posée une fois, à aujourd'hui ou plus tard).
CREATE FUNCTION pharmacie.refuser_reecriture_reprise() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    IF current_setting('app.portee', true) = 'plateforme' THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'pharmacie : journal des reprises en ajout seul (% refusé)', TG_OP USING ERRCODE = '42501';
END;
$$;
CREATE TRIGGER reprise_referentiel_ajout_seul BEFORE UPDATE OR DELETE ON pharmacie.reprise_referentiel
    FOR EACH ROW EXECUTE FUNCTION pharmacie.refuser_reecriture_reprise();
CREATE TRIGGER reprise_referentiel_sans_troncature BEFORE TRUNCATE ON pharmacie.reprise_referentiel
    FOR EACH STATEMENT EXECUTE FUNCTION pharmacie.refuser_troncature_historique();

CREATE FUNCTION pharmacie.reprise_de_la_transaction(p_locataire UUID, p_antimicrobien UUID, p_nature VARCHAR, p_voie VARCHAR,
                                                     p_date DATE) RETURNS pharmacie.reprise_referentiel
    LANGUAGE sql STABLE AS $$
    SELECT r.* FROM pharmacie.reprise_referentiel r
    WHERE r.locataire_id = p_locataire AND r.antimicrobien_id = p_antimicrobien AND r.nature = p_nature
      AND r.voie IS NOT DISTINCT FROM p_voie AND r.date_effet = p_date AND r.transaction_id = pg_current_xact_id()
    ORDER BY r.le DESC LIMIT 1
$$;

CREATE FUNCTION pharmacie.refuser_reecriture_historique_reprise() RETURNS trigger
    LANGUAGE plpgsql AS $$
DECLARE
    v_aujourdhui DATE := (now() AT TIME ZONE 'America/Toronto')::date;
    v_reprise    pharmacie.reprise_referentiel;
BEGIN
    IF current_setting('app.portee', true) = 'plateforme' THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;
        RETURN NEW;
    END IF;
    -- Branches séparées : PL/pgSQL n'évalue pas « AND » en court-circuit, et chaque table a ses propres colonnes.
    IF TG_TABLE_NAME = 'ddd_reference' THEN
        IF TG_OP = 'INSERT' THEN
            IF NEW.effet_du >= v_aujourdhui THEN
                RETURN NEW;
            END IF;
        ELSIF TG_OP = 'DELETE' THEN
            v_reprise := pharmacie.reprise_de_la_transaction(OLD.locataire_id, OLD.antimicrobien_id, 'ANNULATION_DDD', OLD.voie,
                                                             OLD.effet_du);
            IF OLD.effet_du > v_aujourdhui AND v_reprise.id IS NOT NULL THEN
                RETURN OLD;
            END IF;
        ELSE
            v_reprise := pharmacie.reprise_de_la_transaction(OLD.locataire_id, OLD.antimicrobien_id, 'CORRECTION_DDD', OLD.voie,
                                                             OLD.effet_du);
            IF OLD.effet_du <= v_aujourdhui AND v_reprise.id IS NOT NULL AND NEW.locataire_id = OLD.locataire_id
                    AND NEW.antimicrobien_id = OLD.antimicrobien_id AND NEW.voie = OLD.voie AND NEW.effet_du = OLD.effet_du
                    AND NEW.quantite = v_reprise.quantite_apres AND NEW.unite = v_reprise.unite_apres THEN
                RETURN NEW;
            END IF;
        END IF;
    ELSIF TG_OP = 'INSERT' THEN
        IF NEW.debut >= v_aujourdhui THEN
            RETURN NEW;
        END IF;
    ELSIF TG_OP = 'UPDATE' THEN
        IF NEW.locataire_id = OLD.locataire_id AND NEW.antimicrobien_id = OLD.antimicrobien_id AND NEW.debut = OLD.debut THEN
            IF OLD.fin IS NULL AND NEW.fin IS NOT NULL AND NEW.fin >= v_aujourdhui THEN
                RETURN NEW;
            END IF;
            v_reprise := pharmacie.reprise_de_la_transaction(OLD.locataire_id, OLD.antimicrobien_id, 'ANNULATION_RETRAIT', NULL,
                                                             OLD.debut);
            IF OLD.fin > v_aujourdhui AND NEW.fin IS NULL AND v_reprise.fin_avant = OLD.fin THEN
                RETURN NEW;
            END IF;
        END IF;
    END IF;
    RAISE EXCEPTION 'pharmacie : historique en ajout seul (% refusé sur %)', TG_OP, TG_TABLE_NAME USING ERRCODE = '42501';
END;
$$;
DROP TRIGGER ddd_reference_ajout_seul ON pharmacie.ddd_reference;
DROP TRIGGER periode_surveillance_ajout_seul ON pharmacie.periode_surveillance;
CREATE TRIGGER ddd_reference_ajout_seul BEFORE INSERT OR UPDATE OR DELETE ON pharmacie.ddd_reference
    FOR EACH ROW EXECUTE FUNCTION pharmacie.refuser_reecriture_historique_reprise();
CREATE TRIGGER periode_surveillance_ajout_seul BEFORE INSERT OR UPDATE OR DELETE ON pharmacie.periode_surveillance
    FOR EACH ROW EXECUTE FUNCTION pharmacie.refuser_reecriture_historique_reprise();
--rollback DROP TRIGGER periode_surveillance_ajout_seul ON pharmacie.periode_surveillance;
--rollback DROP TRIGGER ddd_reference_ajout_seul ON pharmacie.ddd_reference;
--rollback CREATE TRIGGER ddd_reference_ajout_seul BEFORE INSERT OR UPDATE OR DELETE ON pharmacie.ddd_reference FOR EACH ROW EXECUTE FUNCTION pharmacie.refuser_reecriture_historique();
--rollback CREATE TRIGGER periode_surveillance_ajout_seul BEFORE INSERT OR UPDATE OR DELETE ON pharmacie.periode_surveillance FOR EACH ROW EXECUTE FUNCTION pharmacie.refuser_reecriture_historique();
--rollback DROP FUNCTION pharmacie.refuser_reecriture_historique_reprise();
--rollback DROP FUNCTION pharmacie.reprise_de_la_transaction(UUID, UUID, VARCHAR, VARCHAR, DATE);
--rollback DROP TRIGGER reprise_referentiel_sans_troncature ON pharmacie.reprise_referentiel;
--rollback DROP TRIGGER reprise_referentiel_ajout_seul ON pharmacie.reprise_referentiel;
--rollback DROP FUNCTION pharmacie.refuser_reecriture_reprise();
