--liquibase formatted sql

--changeset vinamedic:pharmacie:006-administration-jour
-- VM-07 (ADR 0047) : la consommation lit les administrations en vigueur d'une période pour toute la population du tenant ;
-- l'index par usager ne la sert pas. Lecture seule : aucune donnée modifiée.
CREATE INDEX administration_jour_ix ON pharmacie.administration (locataire_id, jour);
--rollback DROP INDEX pharmacie.administration_jour_ix;
