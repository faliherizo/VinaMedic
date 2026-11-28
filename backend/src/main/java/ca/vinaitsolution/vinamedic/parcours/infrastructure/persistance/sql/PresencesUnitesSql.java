package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql;

/**
 * Présences par unité (VM-14) : intervalles reconstitués des mouvements effectifs comme pour les co-présences (ST-17), retenus
 * s'ils concernent l'une des unités et chevauchent la période, puis bornés à celle-ci. Les unités arrivent en un texte de UUID
 * séparés par des virgules, déjà validés par l'adaptateur.
 */
public final class PresencesUnitesSql {

    public static final String PRESENCES = """
            WITH mouvements AS (
                SELECT mv.sejour_id, mv.unite_id, mv.debut, mv.nature,
                       LEAD(mv.debut) OVER (PARTITION BY mv.sejour_id ORDER BY mv.debut, mv.rang) AS suivant
                FROM parcours.mouvement mv
                WHERE mv.locataire_id = :locataire AND mv.annule_le IS NULL
                  AND mv.sejour_id IN (SELECT m.sejour_id FROM parcours.mouvement m
                                       WHERE m.locataire_id = :locataire AND m.unite_id = ANY(string_to_array(:unites, ',')::uuid[]))),
            presences AS (
                SELECT sejour_id, unite_id, debut, COALESCE(suivant, 'infinity'::timestamp) AS fin
                FROM mouvements WHERE nature <> 'SORTIE')
            SELECT sejour_id, unite_id, GREATEST(debut, :debut) AS debut, LEAST(fin, :fin) AS fin
            FROM presences
            WHERE unite_id = ANY(string_to_array(:unites, ',')::uuid[]) AND debut < :fin AND fin > :debut
            ORDER BY sejour_id, debut
            LIMIT :limite""";

    private PresencesUnitesSql() {
    }
}
