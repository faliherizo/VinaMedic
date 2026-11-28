--liquibase formatted sql

--changeset vinamedic:parcours:volume-001-sejours context:volume
-- Jeu « volume » de VM-07 (mesure de performance seulement, sli-slo-sla §4.1) : par tenant de mesure, un séjour pour chacun des
-- 2 000 premiers usagers (même rang que pharmacie volume-002 : nom normalisé puis identifiant), pour que les 60 000 doses
-- d'octobre 2026 soient attribuées à une unité et que les jours-présence ne soient pas nuls. Admission le 2026-09-28 à 8 h dans
-- une unité des installations de mesure (organisation volume-001) ; un usager sur trois est transféré le 2026-10-05 à 14 h ; un
-- sur deux sort le 2026-10-20 à 11 h (mouvement SORTIE, sorti_le en projection comme parcours:003), les autres sont en cours.
-- Identités fictives md5(tenant || 'SEJ' || rang).
WITH usagers AS (
    SELECT locataire_id, id, row_number() OVER (PARTITION BY locataire_id ORDER BY nom_normalise, id) AS rang
    FROM patient.patient WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%')
INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le, sorti_le)
SELECT u.locataire_id, md5(u.locataire_id::text || 'SEJ' || u.rang)::uuid, u.id,
       md5(u.locataire_id::text || 'I' || (1 + u.rang % 22))::uuid, 'VOL-V' || lpad(u.rang::text, 5, '0'),
       TIMESTAMP '2026-09-28 08:00', CASE WHEN u.rang % 2 = 0 THEN TIMESTAMP '2026-10-20 11:00' END
FROM usagers u WHERE u.rang <= 2000;
WITH usagers AS (
    SELECT locataire_id, row_number() OVER (PARTITION BY locataire_id ORDER BY nom_normalise, id) AS rang
    FROM patient.patient WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%'),
     mouvements AS (
    SELECT u.locataire_id, u.rang, m.rang AS ordre, m.nature, m.debut, m.unite
    FROM usagers u CROSS JOIN LATERAL (VALUES
        (1, 'ADMISSION', TIMESTAMP '2026-09-28 08:00', 1 + u.rang % 20),
        (2, 'TRANSFERT', TIMESTAMP '2026-10-05 14:00', 1 + (u.rang + 1) % 20),
        (3, 'SORTIE', TIMESTAMP '2026-10-20 11:00', CASE WHEN u.rang % 3 = 0 THEN 1 + (u.rang + 1) % 20 ELSE 1 + u.rang % 20 END))
        AS m(rang, nature, debut, unite)
    WHERE u.rang <= 2000 AND (m.nature <> 'TRANSFERT' OR u.rang % 3 = 0) AND (m.nature <> 'SORTIE' OR u.rang % 2 = 0))
INSERT INTO parcours.mouvement (locataire_id, sejour_id, rang, unite_id, debut, nature)
SELECT m.locataire_id, md5(m.locataire_id::text || 'SEJ' || m.rang)::uuid,
       row_number() OVER (PARTITION BY m.locataire_id, m.rang ORDER BY m.ordre), un.id, m.debut, m.nature
FROM mouvements m
JOIN organisation.unite un ON un.locataire_id = m.locataire_id
 AND un.installation_id = md5(m.locataire_id::text || 'I' || (1 + m.rang % 22))::uuid
 AND un.code = 'U-' || lpad(m.unite::text, 2, '0');
--rollback DELETE FROM parcours.mouvement WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND sejour_id IN (SELECT id FROM parcours.sejour WHERE numero_visite LIKE 'VOL-V%');
--rollback DELETE FROM parcours.sejour WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND numero_visite LIKE 'VOL-V%';
