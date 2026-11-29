--liquibase formatted sql

--changeset vinamedic:suivi:volume-vm09-listes context:volume
-- Jeu « volume » de VM-09 (mesure seulement, plan JMeter vm09) : par tenant de mesure, une liste de l'unité U-01 de l'installation de
-- mesure 1 (organisation volume-001), où paraissent les séjours en cours du jeu parcours volume-001. Identifiant md5(tenant || 'LT1').
INSERT INTO suivi.liste_travail (locataire_id, id, nom, nature_portee, unite_id, specialite_code, cree_par, cree_le, version,
                                 modifie_par, modifie_le)
SELECT u.locataire_id, md5(u.locataire_id::text || 'LT1')::uuid, 'Unité 1 — mesure', 'UNITE', u.id, NULL, 'mesure', now(), 0,
       'mesure', now()
FROM organisation.unite u
WHERE u.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND u.code = 'U-01'
  AND u.installation_id = md5(u.locataire_id::text || 'I1')::uuid;
--rollback DELETE FROM suivi.liste_travail WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
