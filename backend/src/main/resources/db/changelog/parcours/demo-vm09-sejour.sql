--liquibase formatted sql

--changeset vinamedic:parcours:demo-vm09-sejour context:demo
-- VM-09 : séjour en cours FICTIF de l'usager de démonstration de la ligne du temps (patient demo-vm08-usager), admis il y a huit
-- jours dans l'unité « Médecine 4e est » (organisation demo-001) : il paraît dans la liste de travail de cette unité (suivi
-- demo-vm09-listes) et dans la ligne du temps. Médecin, spécialité et motif sont des codes fictifs d'un ADT de démonstration.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le, sorti_le, medecin_systeme,
                             medecin_code, medecin_nom, specialite_systeme, specialite_code, raison_systeme, raison_code, sexe_systeme,
                             sexe_code, age_admission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e090000-0000-4000-8000-000000000201', '5e080000-0000-4000-8000-000000000001',
        '6b2e0d7c-0000-4000-8000-0000000000b1', 'DEMO-VM09-1', date_trunc('day', now()::timestamp) - INTERVAL '8 days' + INTERVAL '9 hours',
        NULL, 'ADT-DEMO', 'MD-0001', 'Dre Fictive Démo', 'ADT-DEMO', 'MED', 'ADT-DEMO', 'PNEU', 'ADT-DEMO', 'F', 78);
INSERT INTO parcours.mouvement (locataire_id, sejour_id, rang, unite_id, debut, nature)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e090000-0000-4000-8000-000000000201', 0, '6b2e0d7c-0000-4000-8000-0000000000c1',
        date_trunc('day', now()::timestamp) - INTERVAL '8 days' + INTERVAL '9 hours', 'ADMISSION');
--rollback DELETE FROM parcours.mouvement WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND sejour_id = '5e090000-0000-4000-8000-000000000201';
--rollback DELETE FROM parcours.sejour WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '5e090000-0000-4000-8000-000000000201';
