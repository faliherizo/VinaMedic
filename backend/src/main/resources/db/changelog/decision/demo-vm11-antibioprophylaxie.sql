--liquibase formatted sql

--changeset vinamedic:decision:demo-vm11-001-types-chirurgie-et-acces context:demo
-- VM-11 : DONNÉES DE DÉMONSTRATION (profil local). Catalogue fictif des types de chirurgie, désigné pour le rôle
-- decision.types-chirurgie, pour les tenants de démonstration et d'e2e ; le rôle d'administration fictif lit la conformité et saisit
-- les cas chirurgicaux ; une règle « durée de prophylaxie » approuvée pour le tenant de démonstration. En production, le catalogue
-- et les règles viennent du gabarit d'amorçage du tenant puis de ses superutilisateurs (ADR 0005) ; aucune donnée de client.
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT t.id::uuid, md5(t.id || 'decision-types-chirurgie')::uuid, 'type-chirurgie',
       '{"fr-CA": "Types de chirurgie", "en-CA": "Surgery types"}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || 'decision-type-chirurgie-' || v.code)::uuid, md5(t.id || 'decision-types-chirurgie')::uuid, v.code,
       v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('ORTHO-PTH', '{"fr-CA": "Prothèse totale de hanche", "en-CA": "Total hip replacement"}', 1),
                   ('COLORECTALE', '{"fr-CA": "Chirurgie colorectale", "en-CA": "Colorectal surgery"}', 2),
                   ('CESARIENNE', '{"fr-CA": "Césarienne", "en-CA": "Caesarean section"}', 3)) AS v(code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'decision.types-chirurgie', md5(t.id || 'decision-types-chirurgie')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('decision.prophylaxie.lire'), ('decision.prophylaxie.saisir')) AS p(permission);
INSERT INTO decision.regle (locataire_id, id, code, libelle_fr, libelle_en, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5d1e0a10-0000-4000-8000-0000000011b1', 'PROPHYLAXIE-DUREE',
        'Antibioprophylaxie prolongée au-delà de 24 h', 'Surgical prophylaxis beyond 24 h', 1, 'approbateur-surveillance',
        TIMESTAMPTZ '2026-01-02 09:00:00-05');
INSERT INTO decision.version_regle (locataire_id, regle_id, numero, strategie, parametres, priorite_code, effet_du, suggestion_fr,
                                    suggestion_en, delai_rearmement_jours, est_active, redige_par, redige_le, statut, decide_par,
                                    decide_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5d1e0a10-0000-4000-8000-0000000011b1', 1, 'PROPHYLAXIE_PROLONGEE',
        '{"fenetreJours": "7", "dureeMaxHeures": "24"}'::jsonb, 'ELEVEE', DATE '2026-01-02',
        'Cesser l''antibioprophylaxie : elle ne se prolonge pas au-delà de 24 h après la chirurgie.',
        'Stop the surgical prophylaxis: it should not continue beyond 24 h after surgery.', 7, true, 'developpeur-local',
        TIMESTAMPTZ '2026-01-01 09:00:00-05', 'APPROUVEE', 'approbateur-surveillance', TIMESTAMPTZ '2026-01-02 09:00:00-05');
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM decision.version_regle WHERE regle_id = '5d1e0a10-0000-4000-8000-0000000011b1';
--rollback DELETE FROM decision.regle WHERE id = '5d1e0a10-0000-4000-8000-0000000011b1';
--rollback DELETE FROM identite.permission_role WHERE permission IN ('decision.prophylaxie.lire', 'decision.prophylaxie.saisir') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'decision.types-chirurgie' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN (SELECT md5(t.id || 'decision-types-chirurgie')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
--rollback DELETE FROM referentiel.catalogue WHERE id IN (SELECT md5(t.id || 'decision-types-chirurgie')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
