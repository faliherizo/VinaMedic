--liquibase formatted sql

--changeset vinamedic:consommation:001-conversion-unite
-- VM-07 (ADR 0047) : seule table du module. Les indicateurs DDD, DOT et LOT sont calculés à la lecture et jamais stockés (MCD §5 :
-- projections) ; une conversion d'unités est une donnée du tenant (aucun facteur codé, ADR 0005) : quantité cible = quantité
-- source × facteur, lue dans les deux sens. Ajout seul : une correction passera par une story de reprise (comme VM-01-R).
CREATE SCHEMA IF NOT EXISTS consommation;
CREATE TABLE consommation.conversion_unite (
    locataire_id UUID           NOT NULL,
    id           UUID           NOT NULL,
    unite_source VARCHAR(40)    NOT NULL,
    unite_cible  VARCHAR(40)    NOT NULL,
    facteur      NUMERIC(24,12) NOT NULL CONSTRAINT conversion_unite_facteur_ck CHECK (facteur > 0),
    definie_le   TIMESTAMPTZ    NOT NULL,
    CONSTRAINT conversion_unite_pk PRIMARY KEY (locataire_id, id),
    -- Même code : identité, jamais une conversion.
    CONSTRAINT conversion_unite_distinctes_ck CHECK (unite_source <> unite_cible)
);
-- Paire non orientée : définir G → MG après MG → G est un doublon (la conversion se lit dans les deux sens), même sous deux
-- demandes simultanées.
CREATE UNIQUE INDEX conversion_unite_paire_uk ON consommation.conversion_unite
    (locataire_id, LEAST(unite_source, unite_cible), GREATEST(unite_source, unite_cible));
ALTER TABLE consommation.conversion_unite ENABLE ROW LEVEL SECURITY;
ALTER TABLE consommation.conversion_unite FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON consommation.conversion_unite
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA consommation TO ${role_application};
-- Ajout seul : le rôle applicatif lit et insère, rien d'autre.
GRANT SELECT, INSERT ON consommation.conversion_unite TO ${role_application};
--rollback REVOKE ALL ON consommation.conversion_unite FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA consommation FROM ${role_application};
--rollback DROP TABLE consommation.conversion_unite;
--rollback DROP SCHEMA consommation;
