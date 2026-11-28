package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.sql;

/**
 * Lectures du port publié {@code ResultatsPatient} (VM-08). La version courante d'un résultat est celle de rang le plus élevé ;
 * l'index {@code resultat_patient_ix} sert la sélection de l'usager, la clé primaire des versions la jointure.
 */
public final class ResultatsPatientSql {

    private static final String COURANTES = """
            WITH courante AS (
                SELECT DISTINCT ON (v.resultat_id) v.resultat_id, v.statut, v.type_specimen_id, v.preleve_le, v.mesures
                FROM laboratoire.resultat r
                JOIN laboratoire.version_resultat v ON v.locataire_id = r.locataire_id AND v.resultat_id = r.id
                WHERE r.locataire_id = :locataire AND r.patient_id = :patient
                ORDER BY v.resultat_id, v.rang DESC
            )
            """;

    /** Cultures : version courante prélevée dans la période et sans mesure suivie ; une ligne de plus que la limite. */
    public static final String CULTURES = COURANTES + """
            SELECT c.resultat_id, c.type_specimen_id, c.preleve_le
            FROM courante c
            WHERE c.preleve_le >= :debut AND c.preleve_le < :fin AND jsonb_array_length(c.mesures) = 0
            ORDER BY c.preleve_le, c.resultat_id
            LIMIT :limite
            """;

    /** Toutes les versions des cultures lues, dans l'ordre de réception. */
    public static final String VERSIONS = """
            SELECT v.resultat_id, v.rang, v.statut, v.recu_le, v.organismes
            FROM laboratoire.version_resultat v
            WHERE v.locataire_id = :locataire AND v.resultat_id IN (:ids)
            ORDER BY v.resultat_id, v.rang
            """;

    /** Mesures de la version courante prélevée dans la période ; une ligne de plus que la limite. */
    public static final String MESURES = COURANTES + """
            SELECT c.resultat_id, c.statut, c.preleve_le, m.mesure ->> 'analyse' AS analyse, m.mesure ->> 'valeur' AS valeur,
                   m.mesure ->> 'unite' AS unite
            FROM courante c
            CROSS JOIN LATERAL jsonb_array_elements(c.mesures) WITH ORDINALITY AS m(mesure, rang)
            WHERE c.preleve_le >= :debut AND c.preleve_le < :fin
            ORDER BY c.preleve_le, c.resultat_id, m.rang
            LIMIT :limite
            """;

    private ResultatsPatientSql() {
    }
}
