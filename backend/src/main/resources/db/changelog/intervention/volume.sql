--liquibase formatted sql

--changeset vinamedic:intervention:volume-vm12-001-interventions context:volume
-- Jeu « volume » de VM-12 (mesure de performance seulement, sli-slo-sla §4.1) : par tenant de mesure, les catalogues des types et
-- des résultats désignés, et 10 000 interventions sur les 10 000 premiers usagers (patient volume-001), chacune consignée puis
-- suivie (deux entrées), un tiers en attente de réponse. Identités fictives md5(tenant || …). Aucune donnée de client.
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT t.id::uuid, md5(t.id || c.cle)::uuid, c.code, c.libelles::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('intervention-types', 'type-intervention', '{"fr-CA": "Types d''intervention", "en-CA": "Intervention types"}'),
                   ('intervention-resultats', 'resultat-intervention',
                    '{"fr-CA": "Résultats d''intervention", "en-CA": "Intervention outcomes"}')) AS c(cle, code, libelles);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || v.cle || '-' || v.code)::uuid, md5(t.id || v.cle)::uuid, v.code, v.libelles::jsonb, v.ordre,
       DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('intervention-types', 'DESESCALADE', '{"fr-CA": "Désescalade", "en-CA": "De-escalation"}', 1),
                   ('intervention-types', 'ARRET', '{"fr-CA": "Arrêt du traitement", "en-CA": "Treatment discontinuation"}', 2),
                   ('intervention-resultats', 'ACCEPTEE', '{"fr-CA": "Acceptée", "en-CA": "Accepted"}', 1),
                   ('intervention-resultats', 'REFUSEE', '{"fr-CA": "Refusée", "en-CA": "Refused"}', 2))
     AS v(cle, code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, d.role, md5(t.id || d.cle)::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('intervention.types', 'intervention-types'), ('intervention.resultats', 'intervention-resultats')) AS d(role, cle);
WITH usagers AS (
    SELECT p.locataire_id, p.id, row_number() OVER (PARTITION BY p.locataire_id ORDER BY p.id) AS rang
    FROM patient.patient p WHERE p.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%')
INSERT INTO intervention.intervention (locataire_id, id, patient_id, alerte_id, du, type_code, resultat_code, recommandation,
                                       dernier_suivi_du, entrees, consignee_le, consignee_par, version, modifie_par, modifie_le)
SELECT u.locataire_id, md5(u.locataire_id::text || 'INTERVENTION' || u.rang)::uuid, u.id, NULL,
       DATE '2026-01-01' - (u.rang % 300)::int, (ARRAY['DESESCALADE', 'ARRET'])[1 + u.rang % 2],
       (ARRAY['ACCEPTEE', 'REFUSEE', NULL])[1 + u.rang % 3], 'Recommandation fictive', DATE '2026-01-01' - (u.rang % 300)::int, 2,
       TIMESTAMPTZ '2026-01-01 08:00:00-05' - (u.rang % 300) * INTERVAL '1 day', 'perf-volume', 1, 'perf-volume',
       TIMESTAMPTZ '2026-01-01 08:00:00-05' - (u.rang % 300) * INTERVAL '1 day'
FROM usagers u WHERE u.rang <= 10000;
INSERT INTO intervention.entree (locataire_id, intervention_id, rang, nature, datee, le, par, type_code, resultat_code, texte, motif)
SELECT i.locataire_id, i.id, 1, 'CONSIGNATION', i.du, i.consignee_le, 'perf-volume', i.type_code, NULL, i.recommandation, NULL
FROM intervention.intervention i WHERE i.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%'
UNION ALL
SELECT i.locataire_id, i.id, 2, 'SUIVI', i.du, i.consignee_le, 'perf-volume', NULL, i.resultat_code, 'Suivi fictif', NULL
FROM intervention.intervention i WHERE i.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM intervention.entree WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM intervention.intervention WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.designation_catalogue WHERE role IN ('intervention.types', 'intervention.resultats') AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND catalogue_id IN (SELECT id FROM referentiel.catalogue WHERE code IN ('type-intervention', 'resultat-intervention'));
--rollback DELETE FROM referentiel.catalogue WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND code IN ('type-intervention', 'resultat-intervention');
