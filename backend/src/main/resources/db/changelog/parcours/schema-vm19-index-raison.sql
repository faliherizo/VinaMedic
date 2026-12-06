--liquibase formatted sql

--changeset vinamedic:parcours:vm19-index-raison
-- VM-19 (EF-17) : filtre et tri des séjours d'une installation par raison d'admission (PV2-3), comme la spécialité et le médecin
-- (schema.sql) ; normes §6.4 : un index par filtre et tri autorisés.
CREATE INDEX sejour_raison_ix ON parcours.sejour (locataire_id, installation_id, raison_code);
--rollback DROP INDEX parcours.sejour_raison_ix;
