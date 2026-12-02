--liquibase formatted sql

--changeset vinamedic:laboratoire:005-evenements
-- VM-16b (ADR 0059) : analyses d'événement positives de la version (ex. toxine de C. difficile sans culture) — valeurs du catalogue
-- que le tenant désigne pour laboratoire.analyses-evenement, retenues quand la valeur observée (OBX-5.1) se traduit dans le catalogue
-- désigné pour laboratoire.resultats-positifs ; au plus 20. Les versions reçues avant VM-16b n'en portent aucune (aucun contenu de
-- message conservé, ENF-021). L'index partiel sert la lecture des corrélations : seules les versions porteuses d'un événement.
ALTER TABLE laboratoire.version_resultat ADD COLUMN evenements UUID[] NOT NULL DEFAULT '{}';
ALTER TABLE laboratoire.version_resultat ADD CONSTRAINT version_evenements_ck CHECK (cardinality(evenements) <= 20);
CREATE INDEX version_resultat_evenements_ix ON laboratoire.version_resultat (locataire_id, preleve_le)
    WHERE cardinality(evenements) > 0;
--rollback DROP INDEX laboratoire.version_resultat_evenements_ix;
--rollback ALTER TABLE laboratoire.version_resultat DROP CONSTRAINT version_evenements_ck;
--rollback ALTER TABLE laboratoire.version_resultat DROP COLUMN evenements;
