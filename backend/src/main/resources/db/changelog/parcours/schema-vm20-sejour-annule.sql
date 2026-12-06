--liquibase formatted sql

--changeset vinamedic:parcours:vm20-sejour-annule
-- VM-20 (EF-22) : annulation de l'admission (ADT^A11 d'eClinibase) ; projection, comme sorti_le, de l'annulation du premier
-- mouvement (parcours.mouvement.annule_le, rang 0), calculée par l'agrégat Sejour. Un séjour annulé est exclu de toutes les
-- lectures (séjours de l'installation, en cours, présences, réadmissions, ventilation, patients-jours) ; rien n'est effacé.
ALTER TABLE parcours.sejour ADD COLUMN annule_le TIMESTAMP;
--rollback ALTER TABLE parcours.sejour DROP COLUMN annule_le;
