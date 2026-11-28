--liquibase formatted sql

--changeset vinamedic:laboratoire:003-mesures-suivies
-- VM-08 (ADR 0049) : mesures des analyses que le tenant suit (FSC, CRP, créatinine, dosages…), retenues dans chaque version du
-- résultat : [{"analyse": uuid de la valeur du catalogue désigné, "valeur": "<=5", "unite": "mg/L" | null}], au plus 100.
-- Aucune donnée de message n'est conservée au-delà de ces valeurs (ENF-021) ; les versions existantes n'en portent aucune.
ALTER TABLE laboratoire.version_resultat ADD COLUMN mesures JSONB NOT NULL DEFAULT '[]'::jsonb;
ALTER TABLE laboratoire.version_resultat ADD CONSTRAINT version_mesures_ck
    CHECK (jsonb_typeof(mesures) = 'array' AND jsonb_array_length(mesures) <= 100);
--rollback ALTER TABLE laboratoire.version_resultat DROP CONSTRAINT version_mesures_ck;
--rollback ALTER TABLE laboratoire.version_resultat DROP COLUMN mesures;
