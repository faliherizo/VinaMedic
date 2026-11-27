--liquibase formatted sql

--changeset vinamedic:patient:volume-001-patients context:volume
-- 200 000 patients pour le tenant de mesure et 100 000 pour chacun des deux voisins (400 000 au total), avec un NAM chacun.
-- Les octets « chiffrés » et l'empreinte sont aléatoires : ils ne servent qu'à donner aux index leur taille réelle.
WITH noms(rang, nom) AS (
    SELECT row_number() OVER () - 1, nom
    FROM unnest(ARRAY['Tremblay', 'Gagnon', 'Roy', 'Côté', 'Bouchard', 'Gauthier', 'Morin', 'Lavoie', 'Fortin', 'Gagné',
                      'Ouellet', 'Pelletier', 'Bélanger', 'Lévesque', 'Bergeron', 'Leblanc', 'Paquette', 'Girard',
                      'Simard', 'Boucher', 'Caron', 'Beaulieu', 'Cloutier', 'Dubé', 'Poirier', 'Fournier', 'Lapointe',
                      'Leclerc', 'Lefebvre', 'Poulin']) AS nom),
     tenants(locataire, volume) AS (
    VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'::uuid, 200000), ('0f3c2b1a-0000-4000-8000-0000000001f1'::uuid, 100000),
           ('0f3c2b1a-0000-4000-8000-0000000001f2'::uuid, 100000)),
     lignes AS (
    SELECT t.locataire, n, gen_random_uuid() AS id, (SELECT nom FROM noms WHERE rang = n % 30) AS nom
    FROM tenants t CROSS JOIN LATERAL generate_series(1, t.volume) AS n)
INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite)
SELECT locataire, id, nom || n, 'Prénom' || (n % 997), upper(translate(nom, 'éèêëàâôûùçÉÈ', 'eeeeaaouucEE')) || n,
       DATE '1930-01-01' + (n % 32000), CASE WHEN n % 10 = 0 THEN 'CONFIRMEE' ELSE 'PROVISOIRE' END
FROM lignes;
INSERT INTO patient.identifiant_patient (locataire_id, id, patient_id, type_identifiant_id, installation_id,
                                         valeur_chiffree, empreinte, longueur, suffixe_visible, est_unique)
SELECT p.locataire_id, gen_random_uuid(), p.id, md5(p.locataire_id::text || 'NAM')::uuid, NULL, decode(md5(random()::text) || md5(random()::text), 'hex'),
       decode(md5(p.id::text) || md5(random()::text), 'hex'), 12, '000', true
FROM patient.patient p
WHERE p.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
ANALYZE patient.patient;
ANALYZE patient.identifiant_patient;
--rollback DELETE FROM patient.identifiant_patient WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM patient.patient WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
