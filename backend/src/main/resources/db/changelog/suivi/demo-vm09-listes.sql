--liquibase formatted sql

--changeset vinamedic:suivi:demo-vm09-listes context:demo
-- VM-09 : liste de travail FICTIVE de l'unité de démonstration « Médecine 4e est » (organisation demo-001) ; l'usager fictif de la
-- ligne du temps (patient demo-vm08-usager) y paraît par son séjour en cours (parcours demo-vm09-sejour).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO suivi.liste_travail (locataire_id, id, nom, nature_portee, unite_id, specialite_code, cree_par, cree_le, version,
                                 modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e090000-0000-4000-8000-000000000101', 'Médecine 4e est', 'UNITE',
        '6b2e0d7c-0000-4000-8000-0000000000c1', NULL, 'demonstration', now(), 0, 'demonstration', now());
--rollback DELETE FROM suivi.liste_travail WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '5e090000-0000-4000-8000-000000000101';
