package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.sql;

/**
 * Antibiogramme cumulé en une requête (VM-14, ADR 0046) : versions courantes définitives du périmètre (R-1 à R-3), premier isolat
 * par usager × organisme (R-4, {@code DISTINCT ON}), interprétation la moins sensible par molécule (R-5), puis comptes S/I/R par
 * organisme × molécule. Seuls des compteurs remontent, jamais une ligne d'isolat. Les listes arrivent chacune en un texte de
 * valeurs séparées par des virgules, déjà validées (UUID, horodatages) ; un texte vide ne filtre pas. Plan dans
 * docs/stories/VM-14.md (§ 7).
 */
public final class AntibiogrammeCumuleSql {

    public static final String COMPTEURS = """
            WITH courantes AS (
                SELECT a.id, a.patient_id, v.numero, v.organisme_id, v.preleve_le
                FROM microbiologie.version_antibiogramme v
                JOIN microbiologie.antibiogramme a ON a.locataire_id = v.locataire_id AND a.id = v.antibiogramme_id
                WHERE v.locataire_id = :locataire AND v.preleve_le >= :debut AND v.preleve_le < :fin
                  AND v.statut IN ('FINAL', 'CORRIGE')
                  AND v.numero = (SELECT max(w.numero) FROM microbiologie.version_antibiogramme w
                                  WHERE w.locataire_id = v.locataire_id AND w.antibiogramme_id = v.antibiogramme_id)
                  AND (:installations = '' OR a.installation_id = ANY(string_to_array(:installations, ',')::uuid[]))
                  AND (:specimens = '' OR v.type_specimen_id = ANY(string_to_array(:specimens, ',')::uuid[]))
                  AND (:organismes = '' OR v.organisme_id = ANY(string_to_array(:organismes, ',')::uuid[]))
                  AND NOT (v.type_specimen_id = ANY(string_to_array(:exclus, ',')::uuid[]))
                  AND (NOT :parUnite OR EXISTS (
                        SELECT 1 FROM unnest(string_to_array(:sejours, ',')::uuid[], string_to_array(:debuts, ',')::timestamp[],
                                             string_to_array(:fins, ',')::timestamp[]) AS p(sejour, debut, fin)
                        WHERE p.sejour = v.sejour_id AND v.preleve_le >= p.debut AND v.preleve_le < p.fin))),
            premiers AS (
                SELECT DISTINCT ON (patient_id, organisme_id) id, numero, organisme_id
                FROM courantes ORDER BY patient_id, organisme_id, preleve_le, id),
            isolats AS (
                SELECT organisme_id, count(*) AS nombre FROM premiers GROUP BY organisme_id),
            retenues AS (
                SELECT p.organisme_id, s.antimicrobien_code,
                       max(CASE s.interpretation WHEN 'R' THEN 3 WHEN 'I' THEN 2 ELSE 1 END) AS rang
                FROM premiers p
                JOIN microbiologie.sensibilite s
                  ON s.locataire_id = :locataire AND s.antibiogramme_id = p.id AND s.numero_version = p.numero
                GROUP BY p.id, p.organisme_id, s.antimicrobien_code)
            SELECT r.organisme_id, i.nombre AS isolats, r.antimicrobien_code,
                   count(*) FILTER (WHERE r.rang = 1) AS sensibles, count(*) FILTER (WHERE r.rang = 2) AS intermediaires,
                   count(*) FILTER (WHERE r.rang = 3) AS resistants
            FROM retenues r JOIN isolats i ON i.organisme_id = r.organisme_id
            GROUP BY r.organisme_id, i.nombre, r.antimicrobien_code
            ORDER BY r.organisme_id, r.antimicrobien_code""";

    private AntibiogrammeCumuleSql() {
    }
}
