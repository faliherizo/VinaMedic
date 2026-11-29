--liquibase formatted sql

--changeset vinamedic:parcours:vm09-index-sejours-en-cours
-- VM-09 (listes de travail) : séjours en cours d'un tenant, par admission, et ceux d'une spécialité ; index partiels sur
-- sorti_le IS NULL (port SejoursEnCours). Le dernier mouvement de chaque séjour se lit par la clé primaire de parcours.mouvement.
CREATE INDEX sejour_en_cours_ix ON parcours.sejour (locataire_id, admis_le, id) WHERE sorti_le IS NULL;
CREATE INDEX sejour_en_cours_specialite_ix ON parcours.sejour (locataire_id, specialite_code, admis_le, id) WHERE sorti_le IS NULL;
--rollback DROP INDEX parcours.sejour_en_cours_specialite_ix;
--rollback DROP INDEX parcours.sejour_en_cours_ix;
