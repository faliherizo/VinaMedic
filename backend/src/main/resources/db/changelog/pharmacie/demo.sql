--liquibase formatted sql

--changeset vinamedic:pharmacie:demo-027-antimicrobiens context:demo
-- VM-01 : référentiel de DÉMONSTRATION (profil local) du tenant fictif : catalogues des voies et des unités désignés (referentiel
-- demo-006) et quatre antimicrobiens fictifs avec DDD et surveillance, pour que l'écran ait un état « tableau ». En production,
-- ces valeurs viennent du gabarit d'amorçage du tenant (ADR 0005) ; aucune donnée de client n'est versionnée.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
-- Amorçage d'un historique passé : portée plateforme, seule admise par le déclencheur d'ajout seul (ADR 0041).
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO pharmacie.parametres (locataire_id, catalogue_voies_id, catalogue_unites_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000007a0', '7c3f1e8d-0000-4000-8000-0000000007b0');
INSERT INTO pharmacie.antimicrobien (locataire_id, id, code, libelle_fr, libelle_en, abreviation, code_atc)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '9e5d7a20-0000-4000-8000-0000000000a1', 'PIP-TAZO',
        'Pipéracilline-tazobactam', 'Piperacillin-tazobactam', 'PIP-TAZO', 'J01CR05'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '9e5d7a20-0000-4000-8000-0000000000a2', 'VANCO',
        'Vancomycine', 'Vancomycin', 'VANCO', 'J01XA01'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '9e5d7a20-0000-4000-8000-0000000000a3', 'MERO',
        'Méropénem', 'Meropenem', 'MERO', 'J01DH02'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '9e5d7a20-0000-4000-8000-0000000000a4', 'CEFTRI',
        'Ceftriaxone', 'Ceftriaxone', 'CEFTRI', 'J01DD04');
INSERT INTO pharmacie.ddd_reference (locataire_id, antimicrobien_id, voie, effet_du, quantite, unite)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, d.antimicrobien::uuid, d.voie, d.effet_du::date, d.quantite, 'G'
FROM (VALUES ('9e5d7a20-0000-4000-8000-0000000000a1', 'IV', '2019-01-01', 14),
             ('9e5d7a20-0000-4000-8000-0000000000a2', 'IV', '2019-01-01', 2),
             ('9e5d7a20-0000-4000-8000-0000000000a2', 'PO', '2019-01-01', 2),
             ('9e5d7a20-0000-4000-8000-0000000000a3', 'IV', '2019-01-01', 3),
             ('9e5d7a20-0000-4000-8000-0000000000a4', 'IV', '2019-01-01', 2))
     AS d(antimicrobien, voie, effet_du, quantite);
INSERT INTO pharmacie.periode_surveillance (locataire_id, antimicrobien_id, debut, fin)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '9e5d7a20-0000-4000-8000-0000000000a3', DATE '2023-01-01', NULL),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '9e5d7a20-0000-4000-8000-0000000000a2', DATE '2023-01-01', DATE '2025-01-01'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '9e5d7a20-0000-4000-8000-0000000000a2', DATE '2025-06-01', NULL);
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM pharmacie.periode_surveillance WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM pharmacie.ddd_reference WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM pharmacie.antimicrobien WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM pharmacie.parametres WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
