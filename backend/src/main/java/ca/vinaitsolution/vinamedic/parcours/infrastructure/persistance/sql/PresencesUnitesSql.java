package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql;

/**
 * Présences par unité (VM-14, VM-07) : séjours chevauchant la période (index {@code sejour_periode_ix}), restreints s'il le faut à
 * ceux qui sont passés par l'une des unités ; intervalles reconstitués de leurs mouvements effectifs comme pour les co-présences
 * (ST-17, une seule fenêtre LEAD par séjour), retenus s'ils chevauchent la période, puis bornés à celle-ci. Les unités arrivent en
 * un texte de UUID séparés par des virgules, déjà validés par l'adaptateur ; {@code :toutes} lève ce filtre.
 */
public final class PresencesUnitesSql {

    public static final String PRESENCES = """
            WITH sejours AS (
                SELECT s.id, s.patient_id, s.installation_id
                FROM parcours.sejour s
                WHERE s.locataire_id = :locataire AND s.annule_le IS NULL AND COALESCE(s.sorti_le, 'infinity'::timestamp) > :debut
                  AND s.admis_le < :fin
                  AND (:toutes OR EXISTS (SELECT 1 FROM parcours.mouvement m WHERE m.locataire_id = s.locataire_id
                       AND m.sejour_id = s.id AND m.unite_id = ANY(string_to_array(:unites, ',')::uuid[])))),
            mouvements AS (
                SELECT mv.sejour_id, se.patient_id, se.installation_id, mv.unite_id, mv.debut, mv.nature,
                       LEAD(mv.debut) OVER (PARTITION BY mv.sejour_id ORDER BY mv.debut, mv.rang) AS suivant
                FROM parcours.mouvement mv JOIN sejours se ON se.id = mv.sejour_id
                WHERE mv.locataire_id = :locataire AND mv.annule_le IS NULL),
            presences AS (
                SELECT sejour_id, patient_id, installation_id, unite_id, debut, COALESCE(suivant, 'infinity'::timestamp) AS fin
                FROM mouvements WHERE nature <> 'SORTIE')
            SELECT sejour_id, patient_id, installation_id, unite_id, GREATEST(debut, :debut) AS debut, LEAST(fin, :fin) AS fin
            FROM presences
            WHERE (:toutes OR unite_id = ANY(string_to_array(:unites, ',')::uuid[])) AND debut < :fin AND fin > :debut
            ORDER BY sejour_id, debut
            LIMIT :limite""";

    private PresencesUnitesSql() {
    }
}
