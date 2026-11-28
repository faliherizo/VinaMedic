--liquibase formatted sql

--changeset vinamedic:laboratoire:004-classement-culture
-- VM-08 (ADR 0049) : une culture se classe POSITIVEMENT, à la réception : le code de l'analyse demandée (OBR-4.1) se traduit dans le
-- catalogue que le tenant désigne pour laboratoire.analyses-culture. Un OBR enfant (antibiogramme en groupe distinct) garde
-- l'identifiant chez la source de son résultat parent (OBR-29) : il n'est jamais une culture à part entière. Les versions reçues
-- avant VM-08 ne sont pas classées (aucun contenu de message conservé, ENF-021).
ALTER TABLE laboratoire.version_resultat ADD COLUMN est_culture BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE laboratoire.version_resultat ADD COLUMN identifiant_parent VARCHAR(50);
--rollback ALTER TABLE laboratoire.version_resultat DROP COLUMN identifiant_parent;
--rollback ALTER TABLE laboratoire.version_resultat DROP COLUMN est_culture;
