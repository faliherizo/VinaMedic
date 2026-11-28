package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.sql;

/**
 * Lectures des antibiogrammes (CQRS, ADR 0003) : requêtes paramétrées à nombre constant par page (aucun N+1). Plans attendus dans
 * docs/stories/VM-05.md (§8).
 */
public final class MicrobiologieSql {

    /** Nombre de cultures (résultats) de l'usager qui portent un antibiogramme : la pagination compte des cultures. */
    public static final String TOTAL_DU_PATIENT = "SELECT count(DISTINCT resultat_id) FROM microbiologie.antibiogramme "
            + "WHERE locataire_id = :locataire AND patient_id = :patient";

    /**
     * Une page de cultures de l'usager (la plus récemment reçue d'abord), avec tous leurs isolats : une culture n'est jamais
     * coupée entre deux pages (index antibiogramme_patient_ix).
     */
    public static final String PAGE_DU_PATIENT = "SELECT a.id, a.resultat_id, a.identifiant_source, a.numero_isolat "
            + "FROM microbiologie.antibiogramme a JOIN (SELECT resultat_id, max(recu_le) AS dernier FROM microbiologie.antibiogramme "
            + "WHERE locataire_id = :locataire AND patient_id = :patient GROUP BY resultat_id ORDER BY dernier DESC, resultat_id "
            + "LIMIT :taille OFFSET :decalage) c ON c.resultat_id = a.resultat_id "
            + "WHERE a.locataire_id = :locataire AND a.patient_id = :patient ORDER BY c.dernier DESC, a.resultat_id, a.numero_isolat";

    /** Versions des antibiogrammes lus, par numéro croissant. */
    public static final String VERSIONS = "SELECT v.antibiogramme_id, v.numero, v.statut, v.organisme_id, v.type_specimen_id, "
            + "v.sejour_id, v.preleve_le, v.recu_le FROM microbiologie.version_antibiogramme v "
            + "WHERE v.locataire_id = :locataire AND v.antibiogramme_id IN (:ids) ORDER BY v.antibiogramme_id, v.numero";

    /** Lignes des antibiogrammes lus (toutes versions), dans l'ordre reçu. */
    public static final String SENSIBILITES = "SELECT s.antibiogramme_id, s.numero_version, s.antimicrobien_code, s.interpretation, "
            + "s.valeur, s.unite, s.methode FROM microbiologie.sensibilite s "
            + "WHERE s.locataire_id = :locataire AND s.antibiogramme_id IN (:ids) "
            + "ORDER BY s.antibiogramme_id, s.numero_version, s.rang";

    /** Version courante (numéro le plus élevé) de chaque antibiogramme, prélevée dans la période ; filtres ajoutés par l'appelant. */
    private static final String COURANTES = "SELECT a.id, a.resultat_id, a.patient_id, a.installation_id, v.numero, v.statut, "
            + "v.organisme_id, v.type_specimen_id, v.sejour_id, v.preleve_le FROM microbiologie.antibiogramme a "
            + "JOIN microbiologie.version_antibiogramme v ON v.locataire_id = a.locataire_id AND v.antibiogramme_id = a.id "
            + "WHERE a.locataire_id = :locataire AND v.numero = (SELECT max(w.numero) FROM microbiologie.version_antibiogramme w "
            + "WHERE w.locataire_id = a.locataire_id AND w.antibiogramme_id = a.id) "
            + "AND v.preleve_le >= :debut AND v.preleve_le < :fin ";

    private static final String ORDRE_BORNE = "ORDER BY v.preleve_le, a.id LIMIT :limite";

    /** Antibiogrammes d'un usager prélevés dans la période (port publié, VM-08). */
    public static final String COURANTES_DU_PATIENT = COURANTES + "AND a.patient_id = :patient " + ORDRE_BORNE;

    /** Isolats testés prélevés dans la période et le périmètre facultatif (port publié, VM-14). */
    public static final String COURANTES_DU_PERIMETRE = COURANTES
            + "AND (CAST(:installation AS uuid) IS NULL OR a.installation_id = CAST(:installation AS uuid)) "
            + "AND (CAST(:specimen AS uuid) IS NULL OR v.type_specimen_id = CAST(:specimen AS uuid)) AND v.statut <> 'RETIRE' "
            + ORDRE_BORNE;

    private MicrobiologieSql() {
    }
}
