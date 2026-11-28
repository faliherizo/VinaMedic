--liquibase formatted sql

--changeset vinamedic:laboratoire:demo-vm08-ligne-du-temps context:demo
-- VM-08 : résultats FICTIFS de l'usager de démonstration de la ligne du temps (patient demo-vm08-usager), datés par rapport au jour
-- d'application pour paraître dans la fenêtre par défaut (14 derniers jours) : une hémoculture reçue préliminaire (J-5) puis
-- finale (J-3), et des analyses suivies (catalogue referentiel demo-vm08-analyses-suivies) : CRP, créatinine, leucocytes,
-- vancomycine résiduelle. Spécimen (hémoculture) et organisme (S. aureus) : valeurs des catalogues de démonstration de VM-14
-- (referentiel demo-009, désignés par laboratoire demo-001).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO laboratoire.resultat (locataire_id, id, patient_id, systeme_source, identifiant_source, recu_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, r.id::uuid, '5e080000-0000-4000-8000-000000000001'::uuid, 'SIL-P',
       r.source, (CURRENT_DATE - r.recu + TIME '14:00') AT TIME ZONE 'America/Toronto'
FROM (VALUES ('5e080000-0000-4000-8000-0000000000b1', 'VM08-HEMO-1', 5),
             ('5e080000-0000-4000-8000-0000000000b2', 'VM08-BIO-1', 6),
             ('5e080000-0000-4000-8000-0000000000b3', 'VM08-BIO-2', 4),
             ('5e080000-0000-4000-8000-0000000000b4', 'VM08-BIO-3', 3),
             ('5e080000-0000-4000-8000-0000000000b5', 'VM08-BIO-4', 1)) AS r(id, source, recu);
INSERT INTO laboratoire.version_resultat (locataire_id, resultat_id, rang, statut, sejour_id, type_specimen_id, organismes,
                                          preleve_le, recu_le, mesures, est_culture)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, v.resultat::uuid, v.rang, v.statut, NULL,
       '7c3f1e8d-0000-4000-8000-000000000912'::uuid, v.organismes::uuid[], CURRENT_DATE - v.preleve + TIME '07:30',
       (CURRENT_DATE - v.recu + TIME '14:00') AT TIME ZONE 'America/Toronto', v.mesures::jsonb,
       v.resultat = '5e080000-0000-4000-8000-0000000000b1'
FROM (VALUES ('5e080000-0000-4000-8000-0000000000b1', 0, 'PRELIMINAIRE', '{}', 6, 5, '[]'),
             ('5e080000-0000-4000-8000-0000000000b1', 1, 'FINAL', '{7c3f1e8d-0000-4000-8000-000000000902}', 6, 3, '[]'),
             ('5e080000-0000-4000-8000-0000000000b2', 0, 'FINAL', '{}', 6, 6,
              '[{"analyse": "5e080000-0000-4000-8000-0000000000c1", "valeur": "15.8", "unite": "10*9/L"},
                {"analyse": "5e080000-0000-4000-8000-0000000000c2", "valeur": "182", "unite": "mg/L"},
                {"analyse": "5e080000-0000-4000-8000-0000000000c3", "valeur": "96", "unite": "µmol/L"}]'),
             ('5e080000-0000-4000-8000-0000000000b3', 0, 'FINAL', '{}', 4, 4,
              '[{"analyse": "5e080000-0000-4000-8000-0000000000c2", "valeur": "121", "unite": "mg/L"},
                {"analyse": "5e080000-0000-4000-8000-0000000000c3", "valeur": "131", "unite": "µmol/L"},
                {"analyse": "5e080000-0000-4000-8000-0000000000c4", "valeur": "21.4", "unite": "mg/L"}]'),
             ('5e080000-0000-4000-8000-0000000000b4', 0, 'FINAL', '{}', 3, 3,
              '[{"analyse": "5e080000-0000-4000-8000-0000000000c1", "valeur": "9.7", "unite": "10*9/L"},
                {"analyse": "5e080000-0000-4000-8000-0000000000c4", "valeur": "14.9", "unite": "mg/L"}]'),
             ('5e080000-0000-4000-8000-0000000000b5', 0, 'FINAL', '{}', 1, 1,
              '[{"analyse": "5e080000-0000-4000-8000-0000000000c2", "valeur": "<5", "unite": "mg/L"},
                {"analyse": "5e080000-0000-4000-8000-0000000000c3", "valeur": "88", "unite": "µmol/L"}]'))
     AS v(resultat, rang, statut, organismes, preleve, recu, mesures);
--rollback DELETE FROM laboratoire.version_resultat WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND resultat_id::text LIKE '5e080000-%';
--rollback DELETE FROM laboratoire.resultat WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id::text LIKE '5e080000-%';
