--liquibase formatted sql

--changeset vinamedic:pharmacie:demo-vm18-prescripteurs context:demo
-- VM-18 : administrations FICTIVES portant leur médecin prescripteur (ORC-12), pour la consommation regroupée ou filtrée par
-- médecin (EF-04, EF-07). Trois prescripteurs fictifs, doses réparties sur les 20 derniers jours ; identifiants et noms inventés.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO pharmacie.administration (locataire_id, id, patient_id, sejour_id, connecteur, systeme_source, identifiant_source, controle,
                                      action, cloture_id, antimicrobien_id, antimicrobien_code, quantite, unite, voie,
                                      administree_le, jour, frequence, ordonnance_source, recue_le, prescripteur_source,
                                      prescripteur_nom)
WITH medecins AS (
    SELECT * FROM (VALUES ('1001001', 'Tremblay, Anne', '9e5d7a20-0000-4000-8000-0000000000a1', 'PIP-TAZO', 4.5, 'Q8H'),
                          ('1002002', 'Gagnon, Louis', '9e5d7a20-0000-4000-8000-0000000000a2', 'VANCO', 1, 'Q12H'),
                          ('1003003', 'Roy, Mélanie', '9e5d7a20-0000-4000-8000-0000000000a1', 'PIP-TAZO', 4.5, 'Q8H'))
        AS m(medecin, nom, antimicrobien, code, quantite, frequence)),
     doses AS (
    SELECT m.*, jour, heure
    FROM medecins m CROSS JOIN generate_series(3, 20, 3) AS jour CROSS JOIN unnest(ARRAY[8, 20]) AS heure)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('vm18-adm-' || medecin || '-' || jour || '-' || heure)::uuid,
       '5e080000-0000-4000-8000-000000000001'::uuid, NULL, 'GESPHARX-DEMO', 'GESPHARX',
       'VM18-' || medecin || '-' || jour || '-' || heure, 'VM18-' || medecin || '-' || jour || '-' || heure, 'AJOUT', NULL,
       antimicrobien::uuid, code, quantite, 'G', 'IV', CURRENT_DATE - jour + heure * INTERVAL '1 hour',
       CURRENT_DATE - jour, frequence, 'ORD-VM18-' || medecin,
       (CURRENT_DATE - jour + heure * INTERVAL '1 hour' + INTERVAL '30 minutes') AT TIME ZONE 'America/Toronto',
       medecin, nom
FROM doses;
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM pharmacie.administration WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND identifiant_source LIKE 'VM18-%';
