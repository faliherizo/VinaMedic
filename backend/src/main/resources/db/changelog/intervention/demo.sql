--liquibase formatted sql

--changeset vinamedic:intervention:demo-vm12-001-catalogues context:demo
-- VM-12 : DONNÉES DE DÉMONSTRATION (profil local). Catalogues fictifs des types et des résultats d'intervention, désignés pour
-- les rôles intervention.types et intervention.resultats, pour les tenants de démonstration et d'e2e. En production, ils viennent
-- du gabarit d'amorçage du tenant puis de ses superutilisateurs (ADR 0005) ; aucune donnée de client n'est versionnée.
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT t.id::uuid, md5(t.id || c.cle)::uuid, c.code, c.libelles::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('intervention-types', 'type-intervention', '{"fr-CA": "Types d''intervention", "en-CA": "Intervention types"}'),
                   ('intervention-resultats', 'resultat-intervention',
                    '{"fr-CA": "Résultats d''intervention", "en-CA": "Intervention outcomes"}')) AS c(cle, code, libelles);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || v.cle || '-' || v.code)::uuid, md5(t.id || v.cle)::uuid, v.code, v.libelles::jsonb, v.ordre,
       DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('intervention-types', 'DESESCALADE', '{"fr-CA": "Désescalade", "en-CA": "De-escalation"}', 1),
                   ('intervention-types', 'ARRET', '{"fr-CA": "Arrêt du traitement", "en-CA": "Treatment discontinuation"}', 2),
                   ('intervention-types', 'PASSAGE_IV_PO', '{"fr-CA": "Passage IV-PO", "en-CA": "IV-to-PO switch"}', 3),
                   ('intervention-types', 'AJUSTEMENT_DOSE', '{"fr-CA": "Ajustement de la dose", "en-CA": "Dose adjustment"}', 4),
                   ('intervention-resultats', 'ACCEPTEE', '{"fr-CA": "Acceptée", "en-CA": "Accepted"}', 1),
                   ('intervention-resultats', 'REFUSEE', '{"fr-CA": "Refusée", "en-CA": "Refused"}', 2),
                   ('intervention-resultats', 'SANS_REPONSE', '{"fr-CA": "Sans réponse", "en-CA": "No response"}', 3))
     AS v(cle, code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, d.role, md5(t.id || d.cle)::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('intervention.types', 'intervention-types'), ('intervention.resultats', 'intervention-resultats')) AS d(role, cle);
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback DELETE FROM referentiel.designation_catalogue WHERE role IN ('intervention.types', 'intervention.resultats') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN (SELECT md5(t.id || c.cle)::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id) CROSS JOIN (VALUES ('intervention-types'), ('intervention-resultats')) AS c(cle));
--rollback DELETE FROM referentiel.catalogue WHERE id IN (SELECT md5(t.id || c.cle)::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id) CROSS JOIN (VALUES ('intervention-types'), ('intervention-resultats')) AS c(cle));
