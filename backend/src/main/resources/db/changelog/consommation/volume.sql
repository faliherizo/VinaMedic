--liquibase formatted sql

--changeset vinamedic:consommation:volume-001-conversions context:volume
-- Jeu « volume » de VM-07 (mesure de performance seulement, sli-slo-sla §4.1) : mêmes conversions que les tenants fictifs pour
-- les trois tenants de mesure. Identifiants déterministes md5(tenant || 'CONV' || source || cible).
INSERT INTO consommation.conversion_unite (locataire_id, id, unite_source, unite_cible, facteur, definie_le)
SELECT t.id::uuid, md5(t.id || 'CONV' || c.source || c.cible)::uuid, c.source, c.cible, c.facteur,
       TIMESTAMPTZ '2026-01-01 00:00:00-05'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('MG', 'G', 0.001), ('MCG', 'MG', 0.001), ('UI', 'MU', 0.000001)) AS c(source, cible, facteur);
--rollback DELETE FROM consommation.conversion_unite WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
