--liquibase formatted sql

--changeset vinamedic:parcours:001-sejour
-- Séjours et mouvements (ST-01, ST-04), alimentés par les systèmes sources. Persistance Spring Data JPA / Hibernate (ADR 0009) ;
-- références logiques au patient, à l'installation et à l'unité (aucune clé étrangère vers un autre module).
CREATE SCHEMA IF NOT EXISTS parcours;
CREATE TABLE parcours.sejour (
    locataire_id    UUID        NOT NULL,
    id              UUID        NOT NULL,
    patient_id      UUID        NOT NULL,
    installation_id UUID        NOT NULL,
    numero_visite   VARCHAR(30) NOT NULL,
    admis_le        TIMESTAMP   NOT NULL,
    sorti_le        TIMESTAMP,
    cree_le         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT sejour_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT sejour_visite_uk UNIQUE (locataire_id, installation_id, numero_visite),
    CONSTRAINT sejour_periode_ck CHECK (sorti_le IS NULL OR sorti_le >= admis_le)
);
CREATE INDEX sejour_patient_ix ON parcours.sejour (locataire_id, patient_id, admis_le DESC);
CREATE TABLE parcours.mouvement (
    locataire_id UUID        NOT NULL,
    sejour_id    UUID        NOT NULL,
    rang         INTEGER     NOT NULL,
    unite_id     UUID        NOT NULL,
    debut        TIMESTAMP   NOT NULL,
    nature       VARCHAR(20) NOT NULL CONSTRAINT mouvement_nature_ck CHECK (nature IN ('ADMISSION', 'TRANSFERT')),
    CONSTRAINT mouvement_pk PRIMARY KEY (locataire_id, sejour_id, rang),
    CONSTRAINT mouvement_sejour_fk FOREIGN KEY (locataire_id, sejour_id) REFERENCES parcours.sejour (locataire_id, id)
);
--rollback DROP TABLE parcours.mouvement;
--rollback DROP TABLE parcours.sejour;
--rollback DROP SCHEMA parcours;

--changeset vinamedic:parcours:002-isolation
ALTER TABLE parcours.sejour ENABLE ROW LEVEL SECURITY;
ALTER TABLE parcours.sejour FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON parcours.sejour
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE parcours.mouvement ENABLE ROW LEVEL SECURITY;
ALTER TABLE parcours.mouvement FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON parcours.mouvement
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA parcours TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON parcours.sejour TO ${role_application};
-- Hibernate réécrit la collection ordonnée des mouvements : suppression permise sur cette seule table enfant.
GRANT SELECT, INSERT, UPDATE, DELETE ON parcours.mouvement TO ${role_application};
--rollback REVOKE ALL ON parcours.sejour, parcours.mouvement FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA parcours FROM ${role_application};

--changeset vinamedic:parcours:003-sortie-et-annulations
-- ST-04 : la sortie devient un mouvement et une annulation ADT (A12, A13) marque le mouvement visé (annule_le) sans le supprimer.
-- sorti_le reste une projection, recalculée à chaque enregistrement. Les séjours déjà clos reçoivent leur mouvement de sortie
-- (unité du dernier mouvement) ; aucune donnée n'est perdue.
ALTER TABLE parcours.mouvement DROP CONSTRAINT mouvement_nature_ck;
ALTER TABLE parcours.mouvement ADD CONSTRAINT mouvement_nature_ck CHECK (nature IN ('ADMISSION', 'TRANSFERT', 'SORTIE'));
ALTER TABLE parcours.mouvement ADD COLUMN annule_le TIMESTAMP;
INSERT INTO parcours.mouvement (locataire_id, sejour_id, rang, unite_id, debut, nature)
SELECT s.locataire_id, s.id, dernier.rang + 1, dernier.unite_id, s.sorti_le, 'SORTIE'
FROM parcours.sejour s
JOIN parcours.mouvement dernier ON dernier.locataire_id = s.locataire_id AND dernier.sejour_id = s.id
WHERE s.sorti_le IS NOT NULL
  AND dernier.rang = (SELECT max(m.rang) FROM parcours.mouvement m WHERE m.locataire_id = s.locataire_id AND m.sejour_id = s.id);
--rollback DELETE FROM parcours.mouvement WHERE nature = 'SORTIE';
--rollback ALTER TABLE parcours.mouvement DROP COLUMN annule_le;
--rollback ALTER TABLE parcours.mouvement DROP CONSTRAINT mouvement_nature_ck;
--rollback ALTER TABLE parcours.mouvement ADD CONSTRAINT mouvement_nature_ck CHECK (nature IN ('ADMISSION', 'TRANSFERT'));

--changeset vinamedic:parcours:004-contexte-clinique
-- ST-16 a (ADR 0027) : contexte clinique du séjour ; codes du système source traduits à la lecture, diagnostic tel que reçu.
ALTER TABLE parcours.sejour
    ADD COLUMN medecin_systeme    VARCHAR(30),
    ADD COLUMN medecin_code       VARCHAR(20),
    ADD COLUMN medecin_nom        VARCHAR(250),
    ADD COLUMN specialite_systeme VARCHAR(30),
    ADD COLUMN specialite_code    VARCHAR(20),
    ADD COLUMN raison_systeme     VARCHAR(30),
    ADD COLUMN raison_code        VARCHAR(20),
    ADD COLUMN diagnostic_code    VARCHAR(20),
    ADD COLUMN diagnostic_libelle VARCHAR(250),
    ADD COLUMN diagnostic_systeme VARCHAR(20);
CREATE INDEX sejour_specialite_ix ON parcours.sejour (locataire_id, installation_id, specialite_code);
CREATE INDEX sejour_medecin_ix ON parcours.sejour (locataire_id, installation_id, medecin_code);
--rollback DROP INDEX parcours.sejour_medecin_ix; DROP INDEX parcours.sejour_specialite_ix;
--rollback ALTER TABLE parcours.sejour DROP COLUMN medecin_systeme, DROP COLUMN medecin_code, DROP COLUMN medecin_nom, DROP COLUMN specialite_systeme, DROP COLUMN specialite_code, DROP COLUMN raison_systeme, DROP COLUMN raison_code, DROP COLUMN diagnostic_code, DROP COLUMN diagnostic_libelle, DROP COLUMN diagnostic_systeme;

--changeset vinamedic:parcours:005-index-readmissions
-- ST-18 : séjours index d'une installation sortis dans une période (le séjour de réadmission est trouvé par sejour_patient_ix).
CREATE INDEX sejour_sortie_ix ON parcours.sejour (locataire_id, installation_id, sorti_le) WHERE sorti_le IS NOT NULL;
--rollback DROP INDEX parcours.sejour_sortie_ix;

--changeset vinamedic:parcours:006-profil-admission
-- ST-20 (ADR 0032) : profil démographique à l'admission, code de sexe reçu et âge en années révolues ; jamais la naissance.
ALTER TABLE parcours.sejour
    ADD COLUMN sexe_systeme  VARCHAR(30),
    ADD COLUMN sexe_code     VARCHAR(20),
    ADD COLUMN age_admission SMALLINT CHECK (age_admission BETWEEN 0 AND 150);
CREATE INDEX sejour_profil_ix ON parcours.sejour (locataire_id, installation_id, age_admission);
--rollback DROP INDEX parcours.sejour_profil_ix;
--rollback ALTER TABLE parcours.sejour DROP COLUMN sexe_systeme, DROP COLUMN sexe_code, DROP COLUMN age_admission;
