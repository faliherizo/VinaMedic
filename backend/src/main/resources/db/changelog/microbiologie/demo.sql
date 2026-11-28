--liquibase formatted sql

--changeset vinamedic:microbiologie:demo-001-antibiogrammes context:demo
-- VM-14 : cultures FICTIVES du tenant de démonstration (profil local) sur deux trimestres (2026-01-03 → 2026-06-29), pour que
-- l'écran « Antibiogramme cumulé » montre un tableau : 60 usagers fictifs à deux cultures chacun (le second isolat n'est pas un
-- premier isolat, CLSI M39), 42 usagers à Escherichia coli (cases visibles au seuil 30), 18 à Staphylococcus aureus (cases sous le
-- seuil, masquées avec leur mention) ; organismes et spécimens de referentiel demo-009, antimicrobiens de pharmacie demo-027.
-- Une version finale par isolat ; interprétations déterministes. Aucune donnée de client, aucun usager réel.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO microbiologie.antibiogramme (locataire_id, id, patient_id, resultat_id, systeme_source, identifiant_source,
                                         numero_isolat, installation_id, recu_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('vm14-demo-atbg-' || n)::uuid, md5('vm14-demo-usager-' || (n % 60))::uuid,
       md5('vm14-demo-culture-' || n)::uuid, 'SIL-P', 'DEMO-' || n, '1', '6b2e0d7c-0000-4000-8000-0000000000b1'::uuid,
       (TIMESTAMP '2026-01-03 08:00' + ((n * 37) % 178) * INTERVAL '1 day' + INTERVAL '30 hours') AT TIME ZONE 'America/Toronto'
FROM generate_series(1, 120) AS g(n);
INSERT INTO microbiologie.version_antibiogramme (locataire_id, antibiogramme_id, numero, statut, organisme_id, type_specimen_id,
                                                 sejour_id, preleve_le, recu_le)
SELECT a.locataire_id, a.id, 1, 'FINAL',
       CASE WHEN c.n % 10 < 7 THEN '7c3f1e8d-0000-4000-8000-000000000901'::uuid ELSE '7c3f1e8d-0000-4000-8000-000000000902'::uuid END,
       CASE WHEN c.n % 4 = 0 THEN '7c3f1e8d-0000-4000-8000-000000000912'::uuid ELSE '7c3f1e8d-0000-4000-8000-000000000911'::uuid END,
       NULL, TIMESTAMP '2026-01-03 08:00' + ((c.n * 37) % 178) * INTERVAL '1 day', a.recu_le
FROM microbiologie.antibiogramme a
CROSS JOIN LATERAL (SELECT substring(a.identifiant_source FROM 6)::int AS n) AS c
WHERE a.locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND a.identifiant_source LIKE 'DEMO-%';
INSERT INTO microbiologie.sensibilite (locataire_id, antibiogramme_id, numero_version, rang, antimicrobien_code, interpretation,
                                       valeur, unite, methode)
SELECT a.locataire_id, a.id, 1, l.rang, l.code, l.interpretation, NULL, NULL, 'CMI'
FROM microbiologie.antibiogramme a
CROSS JOIN LATERAL (SELECT substring(a.identifiant_source FROM 6)::int AS n) AS c
CROSS JOIN LATERAL (VALUES
        (0, CASE WHEN c.n % 10 < 7 THEN 'CEFTRI' ELSE 'VANCO' END,
            CASE WHEN c.n % 10 >= 7 THEN 'S' WHEN c.n % 7 = 0 THEN 'R' WHEN c.n % 11 = 0 THEN 'I' ELSE 'S' END),
        (1, 'PIP-TAZO', CASE WHEN c.n % 13 = 0 THEN 'R' WHEN c.n % 5 = 0 THEN 'I' ELSE 'S' END),
        (2, CASE WHEN c.n % 10 < 7 THEN 'MERO' ELSE NULL END, CASE WHEN c.n % 23 = 0 THEN 'R' ELSE 'S' END)) AS l(rang, code, interpretation)
WHERE a.locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND a.identifiant_source LIKE 'DEMO-%' AND l.code IS NOT NULL;
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM microbiologie.sensibilite WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND antibiogramme_id IN (SELECT id FROM microbiologie.antibiogramme WHERE identifiant_source LIKE 'DEMO-%');
--rollback DELETE FROM microbiologie.version_antibiogramme WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND antibiogramme_id IN (SELECT id FROM microbiologie.antibiogramme WHERE identifiant_source LIKE 'DEMO-%');
--rollback DELETE FROM microbiologie.antibiogramme WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND identifiant_source LIKE 'DEMO-%';
