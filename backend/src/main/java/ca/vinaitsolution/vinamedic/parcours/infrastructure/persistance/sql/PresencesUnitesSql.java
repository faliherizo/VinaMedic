package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql;

/**
 * Présences par unité publiées au calcul de la consommation (VM-07) : séjours du tenant qui chevauchent la période
 * {@code [:debut, :fin)}, leurs mouvements effectifs (non annulés) parcourus par la clé {@code mouvement_pk}, chacun courant
 * jusqu'au suivant (LEAD par séjour) ; la sortie clôt le séjour sans être une présence ; sans suivant, la présence est en cours.
 */
public final class PresencesUnitesSql {

    public static final String PRESENCES = """
            WITH sejours AS (
                SELECT s.locataire_id, s.id, s.patient_id, s.installation_id
                FROM parcours.sejour s
                WHERE s.locataire_id = :locataire AND s.admis_le < :fin AND (s.sorti_le IS NULL OR s.sorti_le >= :debut)),
            mouvements AS (
                SELECT s.id AS sejour_id, s.patient_id, s.installation_id, mv.unite_id, mv.debut, mv.nature,
                       LEAD(mv.debut) OVER (PARTITION BY mv.sejour_id ORDER BY mv.debut, mv.rang) AS suivant
                FROM sejours s
                JOIN parcours.mouvement mv ON mv.locataire_id = s.locataire_id AND mv.sejour_id = s.id
                WHERE mv.annule_le IS NULL)
            SELECT sejour_id, patient_id, installation_id, unite_id, debut, suivant AS fin
            FROM mouvements
            WHERE nature <> 'SORTIE' AND debut < :fin AND (suivant IS NULL OR suivant > :debut)
            ORDER BY sejour_id, debut
            LIMIT :limite""";

    private PresencesUnitesSql() {
    }
}
