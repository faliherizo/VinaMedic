--liquibase formatted sql

--changeset vinamedic:patient:demo-vm19-usagers context:demo
-- VM-19 : deux usagers FICTIFS de démonstration du filtre par motif d'admission (EF-17), hospitalisés dans la même unité que
-- l'usager de la ligne du temps, pour d'autres motifs.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e190001-0000-4000-8000-000000000001', 'Motif-Ortho', 'Démo',
        'MOTIF-ORTHO', DATE '1952-06-02', 'PROVISOIRE'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e190002-0000-4000-8000-000000000002', 'Motif-Infection', 'Démo',
        'MOTIF-INFECTION', DATE '1961-11-20', 'PROVISOIRE');
--rollback DELETE FROM patient.patient WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id IN ('5e190001-0000-4000-8000-000000000001', '5e190002-0000-4000-8000-000000000002');
