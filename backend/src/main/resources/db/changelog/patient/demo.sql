--liquibase formatted sql

--changeset vinamedic:patient:demo-001-sexes context:demo
-- ST-13 bis : le tenant fictif désigne son catalogue des sexes (référentiel demo-003-sexes) ; aucune liste figée (ADR 0005).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO patient.parametres (locataire_id, catalogue_sexes_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000005e0');
--rollback DELETE FROM patient.parametres WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
