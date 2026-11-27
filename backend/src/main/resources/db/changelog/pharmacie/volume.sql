--liquibase formatted sql

--changeset vinamedic:pharmacie:volume-001-antimicrobiens context:volume
-- Jeu « volume » de VM-01 (mesure de performance seulement, sli-slo-sla §4.1) : par tenant de mesure, paramètres désignés
-- (referentiel volume-003), 400 antimicrobiens fictifs, 3 DDD datées chacun (IV 2019 et sa révision 2026, PO 2019), et un sur
-- quatre sous surveillance (une période close, une en cours). Identifiants : md5(tenant || 'ATB' || n), que
-- perf/outils/generer-donnees recalcule sans lire la base.
-- Amorçage d'un historique passé : portée plateforme, seule admise par le déclencheur d'ajout seul (ADR 0041).
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO pharmacie.parametres (locataire_id, catalogue_voies_id, catalogue_unites_id)
SELECT l.locataire::uuid, md5(l.locataire || 'K' || 'voie-administration')::uuid, md5(l.locataire || 'K' || 'unite-dose')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire);
INSERT INTO pharmacie.antimicrobien (locataire_id, id, code, libelle_fr, abreviation, code_atc)
SELECT l.locataire::uuid, md5(l.locataire || 'ATB' || n)::uuid, 'ATB-' || lpad(n::text, 3, '0'), 'Antimicrobien ' || n,
       'A' || n, 'J01' || chr(65 + n % 10) || chr(65 + (n / 10) % 10) || lpad((n % 99 + 1)::text, 2, '0')
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 400) AS n;
INSERT INTO pharmacie.ddd_reference (locataire_id, antimicrobien_id, voie, effet_du, quantite, unite)
SELECT a.locataire_id, a.id, d.voie, d.effet_du, d.base + (substr(a.code, 5)::int % 10), 'G'
FROM pharmacie.antimicrobien a
CROSS JOIN (VALUES ('IV', DATE '2019-01-01', 1), ('IV', DATE '2026-01-01', 2), ('PO', DATE '2019-01-01', 1))
     AS d(voie, effet_du, base)
WHERE a.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO pharmacie.periode_surveillance (locataire_id, antimicrobien_id, debut, fin)
SELECT a.locataire_id, a.id, p.debut, p.fin
FROM pharmacie.antimicrobien a
CROSS JOIN (VALUES (DATE '2023-01-01', DATE '2024-01-01'), (DATE '2025-01-01', NULL::date)) AS p(debut, fin)
WHERE a.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND substr(a.code, 5)::int % 4 = 0;
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM pharmacie.periode_surveillance WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM pharmacie.ddd_reference WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM pharmacie.antimicrobien WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM pharmacie.parametres WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
