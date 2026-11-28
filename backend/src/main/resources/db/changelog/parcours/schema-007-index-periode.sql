--liquibase formatted sql

--changeset vinamedic:parcours:007-index-periode
-- VM-07 et VM-14 : séjours d'un tenant qui chevauchent une période (port PresencesUnites, toutes unités). Une sortie absente vaut
-- « en cours » : l'expression COALESCE(sorti_le, 'infinity') est celle de la requête, pour que l'index serve la borne de début,
-- la plus sélective sur un historique de plusieurs années ; admis_le complète la condition sans relecture de la table.
CREATE INDEX sejour_periode_ix ON parcours.sejour (locataire_id, (COALESCE(sorti_le, 'infinity'::timestamp)), admis_le);
--rollback DROP INDEX parcours.sejour_periode_ix;
