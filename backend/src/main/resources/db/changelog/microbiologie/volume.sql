--liquibase formatted sql

--changeset vinamedic:microbiologie:volume-001-antibiogrammes context:volume
-- Jeu « volume » de VM-05 (mesure de performance seulement, sli-slo-sla §4.1) : par tenant de mesure, 5 000 cultures positives
-- prélevées sur un an, rattachées aux 5 000 premiers usagers du tenant (patient volume-001) ; une culture sur quatre a un second
-- isolat ; chaque isolat a une version préliminaire puis une finale de 20 lignes (antimicrobiens ATB-001 à ATB-020 de pharmacie
-- volume-001). Organismes, spécimen et installation : identités fictives md5(tenant || …). Aucune donnée de client.
WITH tenants(locataire) AS (
    VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'::uuid), ('0f3c2b1a-0000-4000-8000-0000000001f1'::uuid),
           ('0f3c2b1a-0000-4000-8000-0000000001f2'::uuid)),
     usagers AS (
    SELECT p.locataire_id, p.id, row_number() OVER (PARTITION BY p.locataire_id ORDER BY p.id) AS rang
    FROM patient.patient p WHERE p.locataire_id IN (SELECT locataire FROM tenants)),
     cultures AS (
    SELECT u.locataire_id, u.id AS patient_id, u.rang, md5(u.locataire_id::text || 'CULT' || u.rang)::uuid AS resultat_id
    FROM usagers u WHERE u.rang <= 5000),
     isolats AS (
    SELECT c.*, i.numero FROM cultures c CROSS JOIN LATERAL (VALUES (1), (2)) AS i(numero)
    WHERE i.numero = 1 OR c.rang % 4 = 0)
INSERT INTO microbiologie.antibiogramme (locataire_id, id, patient_id, resultat_id, systeme_source, identifiant_source,
                                         numero_isolat, installation_id, recu_le)
SELECT locataire_id, md5(locataire_id::text || 'ATBG' || rang || '-' || numero)::uuid, patient_id, resultat_id, 'PERF',
       'V-' || rang, numero::text, md5(locataire_id::text || 'INST')::uuid,
       TIMESTAMPTZ '2025-11-01 12:00:00-05' + (rang % 365) * INTERVAL '1 day'
FROM isolats;
INSERT INTO microbiologie.version_antibiogramme (locataire_id, antibiogramme_id, numero, statut, organisme_id, type_specimen_id,
                                                 sejour_id, preleve_le, recu_le)
SELECT a.locataire_id, a.id, v.numero, v.statut, md5(a.locataire_id::text || 'ORG' || (a.numero_isolat::int + 1) % 3)::uuid,
       md5(a.locataire_id::text || 'SPEC')::uuid, NULL, (a.recu_le - INTERVAL '6 hours')::timestamp,
       a.recu_le + (v.numero - 1) * INTERVAL '1 day'
FROM microbiologie.antibiogramme a
CROSS JOIN (VALUES (1, 'PRELIMINAIRE'), (2, 'FINAL')) AS v(numero, statut)
WHERE a.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO microbiologie.sensibilite (locataire_id, antibiogramme_id, numero_version, rang, antimicrobien_code, interpretation,
                                       valeur, unite, methode)
SELECT v.locataire_id, v.antibiogramme_id, v.numero, l.rang, 'ATB-' || lpad((l.rang + 1)::text, 3, '0'),
       (ARRAY['S', 'S', 'I', 'R'])[1 + (l.rang + v.numero) % 4], '<=' || (l.rang + 1), 'mg/L', 'MIC'
FROM microbiologie.version_antibiogramme v
CROSS JOIN generate_series(0, 19) AS l(rang)
WHERE v.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
ANALYZE microbiologie.antibiogramme;
ANALYZE microbiologie.version_antibiogramme;
ANALYZE microbiologie.sensibilite;
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM microbiologie.sensibilite WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM microbiologie.version_antibiogramme WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM microbiologie.antibiogramme WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
