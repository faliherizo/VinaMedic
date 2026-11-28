--liquibase formatted sql

--changeset vinamedic:decision:demo-001-priorites-et-regles context:demo
-- VM-10 : DONNÉES DE DÉMONSTRATION (profil local). Échelle de priorité fictive (catalogue du référentiel désigné pour le rôle
-- decision.priorites) pour les tenants de démonstration et d'e2e, et quelques règles approuvées pour le tenant de démonstration.
-- En production, l'échelle et les règles viennent du gabarit d'amorçage du tenant puis de ses superutilisateurs (ADR 0005) ;
-- aucune donnée de client n'est versionnée. Auteur et approbateur : utilisateurs fictifs d'identite demo-001 et demo-006.
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT t.id::uuid, md5(t.id || 'decision-priorites')::uuid, 'priorite-alerte',
       '{"fr-CA": "Priorités d''alerte", "en-CA": "Alert priorities"}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || 'decision-priorite-' || v.code)::uuid, md5(t.id || 'decision-priorites')::uuid, v.code,
       v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('URGENTE', '{"fr-CA": "Urgente", "en-CA": "Urgent"}', 1),
                   ('ELEVEE', '{"fr-CA": "Élevée", "en-CA": "High"}', 2),
                   ('MODEREE', '{"fr-CA": "Modérée", "en-CA": "Moderate"}', 3),
                   ('FAIBLE', '{"fr-CA": "Faible", "en-CA": "Low"}', 4)) AS v(code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'decision.priorites', md5(t.id || 'decision-priorites')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO decision.regle (locataire_id, id, code, libelle_fr, libelle_en, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5d1e0a10-0000-4000-8000-0000000000b1', 'DUREE-CARBAPENEMES',
        'Durée de traitement par carbapénème', 'Carbapenem treatment duration', 1, 'approbateur-surveillance', TIMESTAMPTZ '2026-01-02 09:00:00-05'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5d1e0a10-0000-4000-8000-0000000000b2', 'MOLECULE-SURVEILLEE',
        'Antibiotique sous surveillance prescrit', 'Monitored antibiotic prescribed', 1, 'approbateur-surveillance', TIMESTAMPTZ '2026-01-02 09:00:00-05'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5d1e0a10-0000-4000-8000-0000000000b3', 'DESESCALADE-PIP-TAZO',
        'Désescalade de la pipéracilline-tazobactam', 'Piperacillin-tazobactam de-escalation', 1, 'approbateur-surveillance', TIMESTAMPTZ '2026-01-02 09:00:00-05'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5d1e0a10-0000-4000-8000-0000000000b4', 'DOSE-MEROPENEM',
        'Dose de méropénem hors paramètres', 'Meropenem dose out of range', 1, 'approbateur-surveillance', TIMESTAMPTZ '2026-01-02 09:00:00-05');
INSERT INTO decision.version_regle (locataire_id, regle_id, numero, strategie, parametres, priorite_code, effet_du, suggestion_fr,
                                    suggestion_en, delai_rearmement_jours, est_active, redige_par, redige_le, statut, decide_par,
                                    decide_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, r.regle::uuid, 1, r.strategie, r.parametres::jsonb, r.priorite,
       DATE '2026-01-02', r.suggestion_fr, r.suggestion_en, 7, true, 'developpeur-local', TIMESTAMPTZ '2026-01-01 09:00:00-05',
       'APPROUVEE', 'approbateur-surveillance', TIMESTAMPTZ '2026-01-02 09:00:00-05'
FROM (VALUES ('5d1e0a10-0000-4000-8000-0000000000b1', 'DUREE_DEPASSEE', '{"classesAtc": "J01DH", "dureeMaxJours": "7"}', 'URGENTE',
              'Réévaluer la poursuite du carbapénème au-delà de 7 jours.', 'Reassess continuing the carbapenem beyond 7 days.'),
             ('5d1e0a10-0000-4000-8000-0000000000b2', 'MOLECULE_SURVEILLEE', '{"fenetreJours": "1"}', 'MODEREE',
              'Valider l''indication de l''antibiotique sous surveillance.', 'Validate the indication of the monitored antibiotic.'),
             ('5d1e0a10-0000-4000-8000-0000000000b3', 'DESESCALADE_POSSIBLE',
              '{"molecules": "PIP-TAZO", "alternatives": "CEFTRI", "fenetreJours": "7"}', 'ELEVEE',
              'Envisager la ceftriaxone au vu de l''antibiogramme.', 'Consider ceftriaxone given the susceptibility results.'),
             ('5d1e0a10-0000-4000-8000-0000000000b4', 'PRESCRIPTION_HORS_PARAMETRES',
              '{"molecules": "MERO", "unite": "G", "doseMax": "2", "doseMin": "0.5"}', 'ELEVEE',
              'Vérifier la dose de méropénem prescrite.', 'Check the prescribed meropenem dose.'))
     AS r(regle, strategie, parametres, priorite, suggestion_fr, suggestion_en);
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM decision.version_regle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM decision.regle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'decision.priorites' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN (SELECT md5(t.id || 'decision-priorites')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
--rollback DELETE FROM referentiel.catalogue WHERE id IN (SELECT md5(t.id || 'decision-priorites')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
