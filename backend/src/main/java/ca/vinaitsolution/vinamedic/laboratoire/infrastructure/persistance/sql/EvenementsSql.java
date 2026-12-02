package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.sql;

/**
 * Lecture des événements positifs (VM-16b, ADR 0059) : version courante (rang le plus élevé) de chaque résultat porteur d'un
 * événement, prélevée dans la fenêtre ; une ligne par analyse demandée qu'elle porte ; une ligne de plus que la limite.
 *
 * <p>SQL ({@code JdbcClient}) plutôt que Spring Data JPA (ADR 0009) : projection en lecture seule qui choisit la version courante
 * ({@code DISTINCT ON}) et déplie le tableau des événements ({@code unnest}) sur l'index partiel des versions porteuses ; par JPA,
 * il faudrait charger chaque résultat avec toutes ses versions puis filtrer en mémoire, sans borne.
 */
public final class EvenementsSql {

    public static final String EVENEMENTS = """
            WITH courante AS (
                SELECT DISTINCT ON (v.resultat_id) v.resultat_id, v.sejour_id, v.preleve_le, v.evenements
                FROM laboratoire.version_resultat v
                WHERE v.locataire_id = :locataire
                  AND v.resultat_id IN (SELECT p.resultat_id FROM laboratoire.version_resultat p
                                        WHERE p.locataire_id = :locataire AND cardinality(p.evenements) > 0
                                          AND p.preleve_le >= :debut AND p.preleve_le < :fin)
                ORDER BY v.resultat_id, v.rang DESC
            )
            SELECT r.patient_id, c.sejour_id, e.analyse_id, c.preleve_le
            FROM courante c
            JOIN laboratoire.resultat r ON r.locataire_id = :locataire AND r.id = c.resultat_id
            CROSS JOIN LATERAL unnest(c.evenements) AS e(analyse_id)
            WHERE c.preleve_le >= :debut AND c.preleve_le < :fin
              AND e.analyse_id = ANY(string_to_array(:analyses, ',')::uuid[])
            ORDER BY c.preleve_le, c.resultat_id, e.analyse_id
            LIMIT :limite
            """;

    private EvenementsSql() {
    }
}
