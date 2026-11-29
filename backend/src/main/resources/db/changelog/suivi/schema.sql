--liquibase formatted sql

--changeset vinamedic:suivi:001-listes-de-travail
-- Listes de travail, entrées (ajouts, retraits, annotations) et suivis d'usager (VM-09, EF-09, EF-17 ; MCD §2 : LISTE_TRAVAIL,
-- ENTREE_LISTE, SUIVI_USAGER). Les membres d'une liste ne sont pas copiés : ils se composent à la lecture (ADR 0051). Références
-- logiques à l'unité, à l'usager et au sujet (aucune clé étrangère vers un autre module) ; révision commune (ADR 0040).
CREATE SCHEMA IF NOT EXISTS suivi;
CREATE TABLE suivi.liste_travail (
    locataire_id    UUID         NOT NULL,
    id              UUID         NOT NULL,
    nom             VARCHAR(120) NOT NULL,
    nature_portee   VARCHAR(20)  NOT NULL
        CONSTRAINT liste_travail_nature_ck CHECK (nature_portee IN ('UNITE', 'SPECIALITE', 'PERSONNELLE')),
    unite_id        UUID,
    specialite_code VARCHAR(20),
    cree_par        VARCHAR(200) NOT NULL,
    cree_le         TIMESTAMPTZ  NOT NULL,
    version         BIGINT       NOT NULL DEFAULT 0,
    modifie_par     VARCHAR(200),
    modifie_le      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT liste_travail_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT liste_travail_nom_uk UNIQUE (locataire_id, nom),
    CONSTRAINT liste_travail_portee_ck CHECK ((nature_portee = 'UNITE') = (unite_id IS NOT NULL)
        AND (nature_portee = 'SPECIALITE') = (specialite_code IS NOT NULL))
);
CREATE TABLE suivi.entree_liste (
    locataire_id UUID          NOT NULL,
    liste_id     UUID          NOT NULL,
    patient_id   UUID          NOT NULL,
    est_retiree  BOOLEAN       NOT NULL,
    annotation   VARCHAR(1000),
    cree_le      TIMESTAMPTZ   NOT NULL,
    version      BIGINT        NOT NULL DEFAULT 0,
    modifie_par  VARCHAR(200),
    modifie_le   TIMESTAMPTZ   NOT NULL,
    CONSTRAINT entree_liste_pk PRIMARY KEY (locataire_id, liste_id, patient_id),
    CONSTRAINT entree_liste_liste_fk FOREIGN KEY (locataire_id, liste_id) REFERENCES suivi.liste_travail (locataire_id, id)
);
CREATE TABLE suivi.suivi_usager (
    locataire_id UUID         NOT NULL,
    patient_id   UUID         NOT NULL,
    responsable  VARCHAR(200) NOT NULL,
    depuis       TIMESTAMPTZ  NOT NULL,
    version      BIGINT       NOT NULL DEFAULT 0,
    modifie_par  VARCHAR(200),
    modifie_le   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT suivi_usager_pk PRIMARY KEY (locataire_id, patient_id)
);
--rollback DROP TABLE suivi.suivi_usager;
--rollback DROP TABLE suivi.entree_liste;
--rollback DROP TABLE suivi.liste_travail;
--rollback DROP SCHEMA suivi;

--changeset vinamedic:suivi:002-isolation
ALTER TABLE suivi.liste_travail ENABLE ROW LEVEL SECURITY;
ALTER TABLE suivi.liste_travail FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON suivi.liste_travail
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE suivi.entree_liste ENABLE ROW LEVEL SECURITY;
ALTER TABLE suivi.entree_liste FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON suivi.entree_liste
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE suivi.suivi_usager ENABLE ROW LEVEL SECURITY;
ALTER TABLE suivi.suivi_usager FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON suivi.suivi_usager
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
-- Le rôle applicatif lit, insère et ne met à jour que les colonnes modifiables ; il ne supprime rien.
GRANT USAGE ON SCHEMA suivi TO ${role_application};
GRANT SELECT, INSERT ON suivi.liste_travail TO ${role_application};
GRANT UPDATE (nom, version, modifie_par, modifie_le) ON suivi.liste_travail TO ${role_application};
GRANT SELECT, INSERT ON suivi.entree_liste TO ${role_application};
GRANT UPDATE (est_retiree, annotation, version, modifie_par, modifie_le) ON suivi.entree_liste TO ${role_application};
GRANT SELECT, INSERT ON suivi.suivi_usager TO ${role_application};
GRANT UPDATE (responsable, depuis, version, modifie_par, modifie_le) ON suivi.suivi_usager TO ${role_application};
--rollback REVOKE ALL ON suivi.liste_travail, suivi.entree_liste, suivi.suivi_usager FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA suivi FROM ${role_application};
