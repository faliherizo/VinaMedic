--liquibase formatted sql

--changeset vinamedic:pharmacie:008-prescripteur
-- VM-18 (EF-04, EF-07) : médecin prescripteur transmis avec la dose (ORC-12 du RAS : identifiant chez la source, nom affichable).
-- Colonnes facultatives : les lignes reçues avant VM-18 n'en ont pas, et l'historique en ajout seul n'est jamais réécrit. Index pour
-- le filtre et la ventilation par médecin de la consommation.
ALTER TABLE pharmacie.administration ADD COLUMN prescripteur_source VARCHAR(60);
ALTER TABLE pharmacie.administration ADD COLUMN prescripteur_nom VARCHAR(120);
CREATE INDEX administration_prescripteur_ix ON pharmacie.administration (locataire_id, prescripteur_source, jour)
    WHERE prescripteur_source IS NOT NULL;
--rollback DROP INDEX pharmacie.administration_prescripteur_ix;
--rollback ALTER TABLE pharmacie.administration DROP COLUMN prescripteur_nom;
--rollback ALTER TABLE pharmacie.administration DROP COLUMN prescripteur_source;
