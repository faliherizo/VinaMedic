--liquibase formatted sql

--changeset vinamedic:pharmacie:volume-002-administrations context:volume
-- Jeu « volume » de VM-04 (mesure de performance seulement, sli-slo-sla §4.1) : par tenant de mesure, 2 000 usagers du jeu patient
-- (les premiers par nom normalisé) reçoivent 30 doses chacun sur 10 jours (3 par jour, toutes les 8 heures) d'un antimicrobien
-- du jeu volume-001, IV ou PO ; 2 % des usagers ont leur dernière dose annulée et 2 % leur avant-dernière remplacée (lignes en
-- ajout seul qui clôturent, ADR 0042). Amorçage : portée plateforme.
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO pharmacie.administration (locataire_id, id, patient_id, sejour_id, connecteur, systeme_source, identifiant_source, controle,
                                      action, cloture_id, antimicrobien_id, antimicrobien_code, quantite, unite, voie,
                                      administree_le, jour, frequence, ordonnance_source, recue_le)
WITH usagers AS (
    SELECT locataire_id, id, row_number() OVER (PARTITION BY locataire_id ORDER BY nom_normalise, id) AS rang
    FROM patient.patient WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%'),
     doses AS (
    SELECT u.locataire_id, u.id AS patient_id, u.rang, d, 1 + (u.rang + d / 3) % 400 AS molecule,
           TIMESTAMP '2026-10-01 08:00' + (d / 3) * INTERVAL '1 day' + (d % 3) * INTERVAL '8 hours' AS instant
    FROM usagers u CROSS JOIN generate_series(0, 29) AS d WHERE u.rang <= 2000)
SELECT locataire_id, md5(locataire_id::text || 'ADM' || rang || '-' || d)::uuid, patient_id, NULL, 'GESPHARX-VOLUME', 'GESPHARX',
       'VOL-' || rang || '-' || d, 'VOL-' || rang || '-' || d, 'AJOUT', NULL,
       md5(locataire_id::text || 'ATB' || molecule)::uuid, 'ATB-' || lpad(molecule::text, 3, '0'), 1 + d % 3, 'G',
       CASE WHEN rang % 5 = 0 THEN 'PO' ELSE 'IV' END, instant, instant::date, 'Q8H', 'ORD-' || rang, instant + INTERVAL '1 hour'
FROM doses;
INSERT INTO pharmacie.administration (locataire_id, id, patient_id, sejour_id, connecteur, systeme_source, identifiant_source, controle,
                                      action, cloture_id, antimicrobien_id, antimicrobien_code, quantite, unite, voie,
                                      administree_le, jour, frequence, ordonnance_source, recue_le)
SELECT a.locataire_id, md5(a.id::text || 'CORR')::uuid, a.patient_id, a.sejour_id, a.connecteur, a.systeme_source,
       a.identifiant_source,
       a.controle || '-C', CASE WHEN a.identifiant_source LIKE '%-29' THEN 'ANNULATION' ELSE 'REMPLACEMENT' END, a.id,
       a.antimicrobien_id, a.antimicrobien_code,
       CASE WHEN a.identifiant_source LIKE '%-29' THEN a.quantite ELSE a.quantite + 0.5 END, a.unite, a.voie,
       a.administree_le, a.jour, a.frequence, a.ordonnance_source, a.recue_le + INTERVAL '2 hours'
FROM pharmacie.administration a
WHERE a.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND a.action = 'AJOUT'
  AND ((a.identifiant_source LIKE '%-29' AND split_part(a.identifiant_source, '-', 2)::int % 50 = 0)
    OR (a.identifiant_source LIKE '%-28' AND split_part(a.identifiant_source, '-', 2)::int % 50 = 1));
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM pharmacie.administration WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
