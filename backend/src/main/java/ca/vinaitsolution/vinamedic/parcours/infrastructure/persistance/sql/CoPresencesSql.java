package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql;

/**
 * Co-présences par unité (ST-17) : intervalles de présence reconstitués des mouvements effectifs (chaque mouvement court jusqu'au
 * suivant ; la sortie clôt le séjour ; sans suivant, présence en cours), puis chevauchement avec ceux du patient index.
 */
public final class CoPresencesSql {

    public static final String CO_PRESENCES = """
            WITH mouvements AS (
                SELECT s.patient_id, s.installation_id, mv.unite_id, mv.debut, mv.nature,
                       LEAD(mv.debut) OVER (PARTITION BY mv.sejour_id ORDER BY mv.debut, mv.rang) AS suivant
                FROM parcours.mouvement mv
                JOIN parcours.sejour s ON s.locataire_id = mv.locataire_id AND s.id = mv.sejour_id
                WHERE mv.locataire_id = :locataire AND mv.annule_le IS NULL),
            presences AS (
                SELECT patient_id, installation_id, unite_id, debut, COALESCE(suivant, 'infinity'::timestamp) AS fin
                FROM mouvements WHERE nature <> 'SORTIE'),
            index_ AS (
                SELECT unite_id, GREATEST(debut, :debut) AS debut, LEAST(fin, :fin) AS fin
                FROM presences WHERE patient_id = :patient AND debut < :fin AND fin > :debut)
            SELECT p.patient_id, p.installation_id, p.unite_id, GREATEST(p.debut, i.debut) AS debut, LEAST(p.fin, i.fin) AS fin
            FROM presences p JOIN index_ i ON p.unite_id = i.unite_id AND p.debut < i.fin AND p.fin > i.debut
            WHERE p.patient_id <> :patient
            ORDER BY 4, 1
            LIMIT :limite""";

    private CoPresencesSql() {
    }
}
