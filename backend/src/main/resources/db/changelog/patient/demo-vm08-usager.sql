--liquibase formatted sql

--changeset vinamedic:patient:demo-vm08-usager context:demo
-- VM-08 : usager FICTIF de démonstration de la ligne du temps (administrations, culture préliminaire puis finale, analyses suivies).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e080000-0000-4000-8000-000000000001', 'Ligne-du-temps', 'Démo',
        'LIGNE-DU-TEMPS', DATE '1948-03-14', 'PROVISOIRE');
--rollback DELETE FROM patient.patient WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '5e080000-0000-4000-8000-000000000001';
