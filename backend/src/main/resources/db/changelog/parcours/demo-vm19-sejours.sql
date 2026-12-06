--liquibase formatted sql

--changeset vinamedic:parcours:demo-vm19-sejours context:demo
-- VM-19 : séjours en cours FICTIFS (usagers demo-vm19-usagers) dans l'unité « Médecine 4e est », motifs ORTHO et INF reçus en PV2-3
-- d'un ADT de démonstration : avec le séjour PNEU de demo-vm09-sejour, la liste de l'unité et les séjours de l'installation se
-- filtrent et se trient par trois motifs distincts (EF-17).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le, sorti_le, medecin_systeme,
                             medecin_code, medecin_nom, specialite_systeme, specialite_code, raison_systeme, raison_code, sexe_systeme,
                             sexe_code, age_admission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e190000-0000-4000-8000-000000000201', '5e190001-0000-4000-8000-000000000001',
        '6b2e0d7c-0000-4000-8000-0000000000b1', 'DEMO-VM19-1', date_trunc('day', now()::timestamp) - INTERVAL '5 days' + INTERVAL '14 hours',
        NULL, 'ADT-DEMO', 'MD-0002', 'Dr Fictif Démo', 'ADT-DEMO', 'CHIR', 'ADT-DEMO', 'ORTHO', 'ADT-DEMO', 'M', 74),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e190000-0000-4000-8000-000000000202', '5e190002-0000-4000-8000-000000000002',
        '6b2e0d7c-0000-4000-8000-0000000000b1', 'DEMO-VM19-2', date_trunc('day', now()::timestamp) - INTERVAL '3 days' + INTERVAL '22 hours',
        NULL, 'ADT-DEMO', 'MD-0001', 'Dre Fictive Démo', 'ADT-DEMO', 'MED', 'ADT-DEMO', 'INF', 'ADT-DEMO', 'F', 65);
INSERT INTO parcours.mouvement (locataire_id, sejour_id, rang, unite_id, debut, nature)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e190000-0000-4000-8000-000000000201', 0, '6b2e0d7c-0000-4000-8000-0000000000c1',
        date_trunc('day', now()::timestamp) - INTERVAL '5 days' + INTERVAL '14 hours', 'ADMISSION'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e190000-0000-4000-8000-000000000202', 0, '6b2e0d7c-0000-4000-8000-0000000000c1',
        date_trunc('day', now()::timestamp) - INTERVAL '3 days' + INTERVAL '22 hours', 'ADMISSION');
--rollback DELETE FROM parcours.mouvement WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND sejour_id IN ('5e190000-0000-4000-8000-000000000201', '5e190000-0000-4000-8000-000000000202');
--rollback DELETE FROM parcours.sejour WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id IN ('5e190000-0000-4000-8000-000000000201', '5e190000-0000-4000-8000-000000000202');
