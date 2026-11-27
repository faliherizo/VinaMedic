--liquibase formatted sql

--changeset vinamedic:patient:005-parametres-vers-referentiel
-- ST-13 bis : la désignation du catalogue des sexes est tenue par le référentiel (rôle patient.sexe), journalisable ; le module
-- patient, clinique, reste hors du journal de configuration. Placé après demo.sql : l'amorçage demo-001 précède la suppression.
DROP TABLE patient.parametres;
--rollback CREATE TABLE patient.parametres (locataire_id UUID NOT NULL, catalogue_sexes_id UUID, CONSTRAINT parametres_pk PRIMARY KEY (locataire_id));
