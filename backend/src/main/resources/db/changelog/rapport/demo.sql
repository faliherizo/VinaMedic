--liquibase formatted sql

--changeset vinamedic:rapport:demo-vm15-001-modeles context:demo
-- VM-15 : DONNÉES DE DÉMONSTRATION (profil local). Deux rapports préconfigurés fictifs : consommation par classe ATC des 90 derniers
-- jours, interventions par type et résultat des 365 derniers jours. Aucune donnée de client.
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO rapport.modele_rapport (locataire_id, id, code, libelles, type, criteres, version, modifie_le)
SELECT t.id::uuid, md5(t.id || m.code)::uuid, m.code, m.libelles::jsonb, m.type, m.criteres::jsonb, 0, now()
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES
    ('CONSO-ATC-90J', '{"fr-CA": "Consommation par classe ATC (90 jours)", "en-CA": "Consumption by ATC class (90 days)"}',
     'CONSOMMATION', '{"filtres": {}, "regroupement": "CLASSE_ATC", "joursGlissants": 90}'),
    ('INTERVENTIONS-AN', '{"fr-CA": "Interventions et leur suivi (365 jours)", "en-CA": "Interventions and follow-up (365 days)"}',
     'INTERVENTIONS', '{"filtres": {}, "regroupement": "TYPE_RESULTAT", "joursGlissants": 365}')) AS m(code, libelles, type, criteres);
--rollback SELECT 1;
