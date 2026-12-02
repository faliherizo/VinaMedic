--liquibase formatted sql

--changeset vinamedic:rapport:volume-vm15-001-modeles context:volume
-- Jeu « volume » de VM-15 (mesure de performance seulement, sli-slo-sla §4.1) : par tenant de mesure, un rapport préconfiguré de
-- consommation d'octobre 2026 (période fixe, celle des administrations du jeu volume) que le tir vm15 exécute puis revoit sur la
-- version lue. Identités fictives md5(tenant || …).
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO rapport.modele_rapport (locataire_id, id, code, libelles, type, criteres, version, modifie_le)
SELECT t.id::uuid, md5(t.id || 'modele-rapport-volume')::uuid, 'VOLUME-CONSO-OCT', '{"fr-CA": "Consommation d''octobre (mesure)"}'::jsonb,
       'CONSOMMATION', '{"filtres": {}, "regroupement": "MOLECULE", "du": "2026-10-01", "au": "2026-10-31"}'::jsonb, 0, now()
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM rapport.modele_rapport WHERE code = 'VOLUME-CONSO-OCT';
