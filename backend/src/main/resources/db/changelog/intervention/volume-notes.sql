--liquibase formatted sql

--changeset vinamedic:intervention:volume-vm13-001-notes context:volume
-- Jeu « volume » de VM-13 (mesure de performance seulement, sli-slo-sla §4.1) : par tenant de mesure, le catalogue des types de
-- document désigné et un modèle de note actif, dont le tir vm13 génère des notes. Identités fictives md5(tenant || …).
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT t.id::uuid, md5(t.id || 'intervention-types-documents')::uuid, 'type-document-note',
       '{"fr-CA": "Types de document des notes", "en-CA": "Note document types"}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || 'intervention-types-documents-NOTE-ATB')::uuid, md5(t.id || 'intervention-types-documents')::uuid,
       'NOTE-ATB', '{"fr-CA": "Note d''antibiogouvernance", "en-CA": "Antimicrobial stewardship note"}'::jsonb, 1, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'intervention.types-documents', md5(t.id || 'intervention-types-documents')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO intervention.modele_note (locataire_id, id, code, libelles, type_document, corps, est_actif, version, modifie_le)
SELECT t.id::uuid, md5(t.id || 'modele-note-volume')::uuid, 'VOLUME-ATB', '{"fr-CA": "Révision (mesure)"}'::jsonb, 'NOTE-ATB',
       'Révision du {{date}} — {{type}}. Recommandation : {{recommandation}}. Résultat : {{resultat}}.', true, 0, now()
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback SELECT 1;
