--liquibase formatted sql

--changeset vinamedic:intervention:demo-vm13-001-notes context:demo
-- VM-13 : DONNÉES DE DÉMONSTRATION (profil local). Catalogue fictif des types de document désigné pour intervention.types-documents,
-- un modèle de note préétabli et le type d'identifiant NAM imprimé sur les notes, pour les tenants de démonstration et d'e2e. En
-- production, ils viennent du gabarit d'amorçage du tenant puis de ses superutilisateurs (ADR 0005) ; aucune donnée de client.
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT t.id::uuid, md5(t.id || 'intervention-types-documents')::uuid, 'type-document-note',
       '{"fr-CA": "Types de document des notes", "en-CA": "Note document types"}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || 'intervention-types-documents-' || v.code)::uuid, md5(t.id || 'intervention-types-documents')::uuid,
       v.code, v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('NOTE-ATB', '{"fr-CA": "Note d''antibiogouvernance", "en-CA": "Antimicrobial stewardship note"}', 1),
                   ('CONSULT-PHARM', '{"fr-CA": "Consultation pharmaceutique", "en-CA": "Pharmacy consultation"}', 2))
     AS v(code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'intervention.types-documents', md5(t.id || 'intervention-types-documents')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO intervention.modele_note (locataire_id, id, code, libelles, type_document, corps, est_actif, version, modifie_le)
SELECT t.id::uuid, md5(t.id || 'modele-note-revision')::uuid, 'REVISION-ATB',
       '{"fr-CA": "Révision de l''antibiothérapie", "en-CA": "Antimicrobial therapy review"}'::jsonb, 'NOTE-ATB',
       'Révision de l''antibiothérapie du {{date}}.' || chr(10) || 'Intervention : {{type}}.' || chr(10)
           || 'Recommandation : {{recommandation}}' || chr(10) || 'Résultat : {{resultat}}' || chr(10)
           || 'Suggestion : réévaluer le spectre à 48-72 h selon les cultures, préférer la voie orale dès que possible.',
       true, 0, now()
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO intervention.parametres_notes (locataire_id, type_assurance_maladie)
SELECT ti.locataire_id, ti.id FROM referentiel.type_identifiant ti
WHERE ti.code = 'NAM' AND ti.locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback SELECT 1;
