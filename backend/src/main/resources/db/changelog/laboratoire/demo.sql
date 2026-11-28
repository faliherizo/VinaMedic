--liquibase formatted sql

--changeset vinamedic:laboratoire:demo-001-catalogues-designes context:demo
-- VM-14 : le laboratoire du tenant de démonstration désigne les catalogues FICTIFS des spécimens et des organismes
-- (referentiel demo-009), pour que l'antibiogramme cumulé de démonstration porte des libellés et que ses paramètres proposent des
-- spécimens de dépistage. Aucun code d'observation n'est désigné (aucun message ORU n'est reçu en démonstration).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO laboratoire.parametres (locataire_id, catalogue_specimens_id, catalogue_organismes_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000009c0', '7c3f1e8d-0000-4000-8000-0000000009a0')
ON CONFLICT (locataire_id) DO UPDATE SET catalogue_specimens_id = EXCLUDED.catalogue_specimens_id,
                                         catalogue_organismes_id = EXCLUDED.catalogue_organismes_id;
--rollback DELETE FROM laboratoire.parametres WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
