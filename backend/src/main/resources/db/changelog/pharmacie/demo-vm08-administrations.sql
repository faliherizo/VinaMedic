--liquibase formatted sql

--changeset vinamedic:pharmacie:demo-vm08-administrations context:demo
-- VM-08 : administrations FICTIVES de l'usager de démonstration de la ligne du temps (patient demo-vm08-usager), datées par
-- rapport au jour d'application : pipéracilline-tazobactam IV aux 8 h de J-7 à J-5, interrompue deux jours puis reprise J-2 et
-- J-1 (deux périodes) ; vancomycine IV aux 12 h de J-6 à J-3. Antimicrobiens du référentiel de démonstration (demo-027).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO pharmacie.administration (locataire_id, id, patient_id, sejour_id, connecteur, systeme_source, identifiant_source, controle,
                                      action, cloture_id, antimicrobien_id, antimicrobien_code, quantite, unite, voie,
                                      administree_le, jour, frequence, ordonnance_source, recue_le)
WITH doses AS (
    SELECT 'PTZ' AS cle, '9e5d7a20-0000-4000-8000-0000000000a1' AS antimicrobien, 'PIP-TAZO' AS code, 4.5 AS quantite, 'Q8H' AS frequence,
           jour, heure
    FROM unnest(ARRAY[7, 6, 5, 2, 1]) AS jour CROSS JOIN unnest(ARRAY[0, 8, 16]) AS heure
    UNION ALL
    SELECT 'VAN', '9e5d7a20-0000-4000-8000-0000000000a2', 'VANCO', 1, 'Q12H', jour, heure
    FROM unnest(ARRAY[6, 5, 4, 3]) AS jour CROSS JOIN unnest(ARRAY[8, 20]) AS heure)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('vm08-adm-' || cle || '-' || jour || '-' || heure)::uuid,
       '5e080000-0000-4000-8000-000000000001'::uuid, NULL, 'GESPHARX-DEMO', 'GESPHARX',
       'VM08-' || cle || '-' || jour || '-' || heure, 'VM08-' || cle || '-' || jour || '-' || heure, 'AJOUT', NULL,
       antimicrobien::uuid, code, quantite, 'G', 'IV', CURRENT_DATE - jour + heure * INTERVAL '1 hour',
       CURRENT_DATE - jour, frequence, 'ORD-VM08-' || cle,
       (CURRENT_DATE - jour + heure * INTERVAL '1 hour' + INTERVAL '30 minutes') AT TIME ZONE 'America/Toronto'
FROM doses;
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM pharmacie.administration WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND identifiant_source LIKE 'VM08-%';
