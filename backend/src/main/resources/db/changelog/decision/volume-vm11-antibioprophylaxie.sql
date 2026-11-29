--liquibase formatted sql

--changeset vinamedic:decision:volume-vm11-001-chirurgies context:volume
-- Jeu « volume » de VM-11 (mesure de performance seulement, sli-slo-sla §4.1, plan JMeter vm11) : par tenant de mesure, un
-- catalogue de trois types de chirurgie désigné (decision.types-chirurgie), le rôle d'administration fictif qui lit et saisit, et
-- 400 cas chirurgicaux sur les 400 premiers usagers, incisions réparties sur les 30 jours précédant le chargement (la conformité
-- d'un mois juge donc ≈ 400 chirurgies, sous la borne de 500). Identités fictives md5(tenant || …). Aucune donnée de client.
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT t.id::uuid, md5(t.id || 'decision-types-chirurgie')::uuid, 'type-chirurgie',
       '{"fr-CA": "Types de chirurgie", "en-CA": "Surgery types"}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || 'decision-type-chirurgie-' || v.code)::uuid, md5(t.id || 'decision-types-chirurgie')::uuid, v.code,
       v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('TYPE-A', '{"fr-CA": "Type fictif A", "en-CA": "Fictitious type A"}', 1),
                   ('TYPE-B', '{"fr-CA": "Type fictif B", "en-CA": "Fictitious type B"}', 2),
                   ('TYPE-C', '{"fr-CA": "Type fictif C", "en-CA": "Fictitious type C"}', 3)) AS v(code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'decision.types-chirurgie', md5(t.id || 'decision-types-chirurgie')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('decision.prophylaxie.lire'), ('decision.prophylaxie.saisir')) AS p(permission);
WITH usagers AS (
    SELECT p.locataire_id, p.id, row_number() OVER (PARTITION BY p.locataire_id ORDER BY p.id) AS rang
    FROM patient.patient p WHERE p.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%')
INSERT INTO decision.chirurgie (locataire_id, id, patient_id, type_code, incision_le, fin_le, source, saisie_par, saisie_le,
                                version, modifie_par, modifie_le)
SELECT u.locataire_id, md5(u.locataire_id::text || 'CHIRURGIE' || u.rang)::uuid, u.id,
       (ARRAY['TYPE-A', 'TYPE-B', 'TYPE-C'])[u.rang % 3 + 1],
       date_trunc('day', now()::timestamp) - make_interval(days => (u.rang % 30)::int) + INTERVAL '8 hours',
       date_trunc('day', now()::timestamp) - make_interval(days => (u.rang % 30)::int) + INTERVAL '10 hours',
       'SAISIE', 'redacteur-volume', now(), 0, 'redacteur-volume', now()
FROM usagers u WHERE u.rang <= 400;
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM decision.chirurgie WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM identite.permission_role WHERE permission IN ('decision.prophylaxie.lire', 'decision.prophylaxie.saisir') AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'decision.types-chirurgie' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN (SELECT md5(t.id || 'decision-types-chirurgie')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
--rollback DELETE FROM referentiel.catalogue WHERE id IN (SELECT md5(t.id || 'decision-types-chirurgie')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
