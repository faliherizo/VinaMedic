--liquibase formatted sql

--changeset vinamedic:laboratoire:demo-vm17-creatinine context:demo
-- VM-17 : créatinine FICTIVE de l'usager de démonstration de la ligne du temps (patient demo-vm08-usager), prélevée le jour
-- d'application : 152 µmol/L, au-delà du seuil de la règle de démonstration « Ajustement rénal » (decision:demo-vm17), alors que
-- la pipéracilline-tazobactam est encore administrée (pharmacie:demo-vm08). Analyse : valeur CREAT du catalogue
-- demo-vm08-analyses-suivies ; aucun code de laboratoire n'est dans le logiciel.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO laboratoire.resultat (locataire_id, id, patient_id, systeme_source, identifiant_source, recu_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e170000-0000-4000-8000-0000000000b1', '5e080000-0000-4000-8000-000000000001',
        'SIL-P', 'VM17-CREAT-J0', (CURRENT_DATE + TIME '10:00') AT TIME ZONE 'America/Toronto');
INSERT INTO laboratoire.version_resultat (locataire_id, resultat_id, rang, statut, sejour_id, type_specimen_id, organismes,
                                          preleve_le, recu_le, mesures, est_culture)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e170000-0000-4000-8000-0000000000b1', 0, 'FINAL', NULL,
        '7c3f1e8d-0000-4000-8000-000000000912', '{}', CURRENT_DATE + TIME '07:30',
        (CURRENT_DATE + TIME '10:00') AT TIME ZONE 'America/Toronto',
        '[{"analyse": "5e080000-0000-4000-8000-0000000000c3", "valeur": "152", "unite": "µmol/L"}]'::jsonb, false);
--rollback DELETE FROM laboratoire.version_resultat WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND resultat_id = '5e170000-0000-4000-8000-0000000000b1';
--rollback DELETE FROM laboratoire.resultat WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '5e170000-0000-4000-8000-0000000000b1';
