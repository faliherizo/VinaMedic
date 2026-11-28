--liquibase formatted sql

--changeset vinamedic:consommation:demo-001-conversions context:demo
-- VM-07 : conversions d'unités de DÉMONSTRATION des tenants fictifs (écran /consommation, e2e vm07 : une dose en mg se compte
-- contre une DDD en g). En production, chaque tenant définit les siennes (POST /api/v1/consommation/conversions) ; aucune donnée
-- de client n'est versionnée. Identifiants déterministes md5(tenant || 'CONV' || source || cible).
INSERT INTO consommation.conversion_unite (locataire_id, id, unite_source, unite_cible, facteur, definie_le)
SELECT t.id::uuid, md5(t.id || 'CONV' || c.source || c.cible)::uuid, c.source, c.cible, c.facteur,
       TIMESTAMPTZ '2026-01-01 00:00:00-05'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('MG', 'G', 0.001), ('MCG', 'MG', 0.001), ('UI', 'MU', 0.000001)) AS c(source, cible, facteur);
--rollback DELETE FROM consommation.conversion_unite WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
