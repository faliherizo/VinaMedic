--liquibase formatted sql

--changeset vinamedic:decision:volume-001-alertes context:volume
-- Jeu « volume » de VM-10 (mesure de performance seulement, sli-slo-sla §4.1) : par tenant de mesure, une échelle de quatre
-- priorités désignée (decision.priorites), 20 règles approuvées (stratégie « molécule sous surveillance ») et 20 000 alertes sur
-- les 10 000 premiers usagers du tenant (patient volume-001), réparties sur les états et les priorités, chacune avec sa ligne
-- d'historique. Identités fictives md5(tenant || …). Aucune donnée de client.
SELECT set_config('app.portee', 'plateforme', true);
WITH tenants(locataire) AS (
    VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
           ('0f3c2b1a-0000-4000-8000-0000000001f2'))
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT locataire::uuid, md5(locataire || 'decision-priorites')::uuid, 'priorite-alerte',
       '{"fr-CA": "Priorités d''alerte", "en-CA": "Alert priorities"}'::jsonb
FROM tenants;
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || 'decision-priorite-' || v.code)::uuid, md5(t.id || 'decision-priorites')::uuid, v.code,
       v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('URGENTE', '{"fr-CA": "Urgente", "en-CA": "Urgent"}', 1),
                   ('ELEVEE', '{"fr-CA": "Élevée", "en-CA": "High"}', 2),
                   ('MODEREE', '{"fr-CA": "Modérée", "en-CA": "Moderate"}', 3),
                   ('FAIBLE', '{"fr-CA": "Faible", "en-CA": "Low"}', 4)) AS v(code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'decision.priorites', md5(t.id || 'decision-priorites')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO decision.regle (locataire_id, id, code, libelle_fr, libelle_en, version, modifie_par, modifie_le)
SELECT t.id::uuid, md5(t.id || 'REGLE' || r.rang)::uuid, 'REGLE-' || lpad(r.rang::text, 3, '0'), 'Règle fictive ' || r.rang,
       'Fictitious rule ' || r.rang, 1, 'approbateur-volume', TIMESTAMPTZ '2025-01-02 09:00:00-05'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN generate_series(1, 20) AS r(rang);
INSERT INTO decision.version_regle (locataire_id, regle_id, numero, strategie, parametres, priorite_code, effet_du, suggestion_fr,
                                    suggestion_en, delai_rearmement_jours, est_active, redige_par, redige_le, statut, decide_par,
                                    decide_le)
SELECT r.locataire_id, r.id, 1, 'MOLECULE_SURVEILLEE', '{"fenetreJours": "1"}'::jsonb,
       (ARRAY['URGENTE', 'ELEVEE', 'MODEREE', 'FAIBLE'])[1 + (substr(r.code, 7)::int % 4)], DATE '2025-01-02',
       'Suggestion fictive', 'Fictitious suggestion', 7, true, 'redacteur-volume', TIMESTAMPTZ '2025-01-01 09:00:00-05',
       'APPROUVEE', 'approbateur-volume', TIMESTAMPTZ '2025-01-02 09:00:00-05'
FROM decision.regle r WHERE r.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
WITH usagers AS (
    SELECT p.locataire_id, p.id, row_number() OVER (PARTITION BY p.locataire_id ORDER BY p.id) AS rang
    FROM patient.patient p WHERE p.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%'),
     cles AS (
    SELECT u.locataire_id, u.id AS patient_id, u.rang, n.numero, (u.rang * 2 + n.numero) % 20 + 1 AS regle_rang
    FROM usagers u CROSS JOIN (VALUES (0), (1)) AS n(numero) WHERE u.rang <= 10000)
INSERT INTO decision.alerte (locataire_id, id, patient_id, regle_id, version_regle, strategie, nature, priorite_code, priorite_rang,
                             etat, reportee_au, motif_code, motif_arguments, suggestion_fr, suggestion_en, nouvelle_du, close_du,
                             emise_le, constate_le, version, modifie_par, modifie_le)
SELECT c.locataire_id, md5(c.locataire_id::text || 'ALERTE' || c.rang || '-' || c.numero)::uuid, c.patient_id,
       md5(c.locataire_id::text || 'REGLE' || c.regle_rang)::uuid, 1, 'MOLECULE_SURVEILLEE', 'ALERTE',
       (ARRAY['URGENTE', 'ELEVEE', 'MODEREE', 'FAIBLE'])[1 + c.regle_rang % 4], 1 + c.regle_rang % 4,
       e.etat, CASE WHEN e.etat = 'REPORTEE' THEN DATE '2027-06-01' END, 'decision.motif.molecule-surveillee',
       '{"molecules": "ATB-001"}'::jsonb, 'Suggestion fictive', 'Fictitious suggestion', DATE '2026-01-01',
       CASE WHEN e.etat IN ('TRAITEE', 'IMPERTINENTE') THEN DATE '2026-01-02' END,
       TIMESTAMPTZ '2026-01-01 08:00:00-05' - (c.rang % 300) * INTERVAL '1 hour',
       TIMESTAMPTZ '2026-01-01 08:00:00-05' - (c.rang % 300) * INTERVAL '1 hour', 0, NULL,
       TIMESTAMPTZ '2026-01-01 08:00:00-05'
FROM cles c
CROSS JOIN LATERAL (SELECT (ARRAY['NOUVELLE', 'VUE', 'REPORTEE', 'TRAITEE', 'IMPERTINENTE'])[1 + (c.rang + c.numero) % 5] AS etat) e;
INSERT INTO decision.historique_alerte (locataire_id, alerte_id, rang, etat, le, par, reportee_au, motif)
SELECT a.locataire_id, a.id, 1, 'NOUVELLE', a.emise_le, NULL, NULL, NULL
FROM decision.alerte a WHERE a.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM decision.historique_alerte WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM decision.alerte WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM decision.version_regle WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM decision.regle WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'decision.priorites' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND code IN ('URGENTE', 'ELEVEE', 'MODEREE', 'FAIBLE');
--rollback DELETE FROM referentiel.catalogue WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND code = 'priorite-alerte';
