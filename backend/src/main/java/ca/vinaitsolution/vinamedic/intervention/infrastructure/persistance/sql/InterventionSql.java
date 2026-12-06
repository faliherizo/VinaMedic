package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.sql;

/**
 * Requêtes du module {@code intervention} : écriture conditionnelle de la projection sur la version lue (ADR 0040 ; 0 ligne ⇒
 * version dépassée ou intervention absente), révision courante, et lectures paginées (CQRS, ADR 0003) — filtres facultatifs
 * passés en paramètres, jamais concaténés.
 */
public final class InterventionSql {

    /** Projection de l'historique et révision, sur la version lue : verrouille la ligne jusqu'à la fin de la transaction. */
    public static final String PROJECTION = "UPDATE intervention.intervention SET type_code = :type, resultat_code = :resultat, "
            + "recommandation = :recommandation, dernier_suivi_du = :dernierSuivi, entrees = :entrees, version = :version, "
            + "modifie_par = :auteur, modifie_le = :le WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    /** Révision courante (instant en millisecondes), relue sans passer par le contexte de persistance. */
    public static final String REVISION_COURANTE = "SELECT version, modifie_par, (extract(epoch FROM modifie_le) * 1000)::bigint "
            + "FROM intervention.intervention WHERE locataire_id = :locataire AND id = :id";

    private static final String COLONNES = "i.id, i.patient_id, i.alerte_id, i.du, i.type_code, i.resultat_code, i.recommandation, "
            + "i.consignee_le, i.consignee_par, i.dernier_suivi_du, i.entrees, i.version FROM intervention.intervention i ";

    /** Filtres combinés (VM-26) : un tableau vide ne restreint rien ; valeurs d'un filtre en OU, filtres en ET ; bornes incluses. */
    private static final String FILTRES = "WHERE i.locataire_id = :locataire "
            + "AND (CAST(:patient AS uuid) IS NULL OR i.patient_id = CAST(:patient AS uuid)) "
            + "AND (cardinality(CAST(:types AS varchar[])) = 0 OR i.type_code = ANY(CAST(:types AS varchar[]))) "
            + "AND (cardinality(CAST(:resultats AS varchar[])) = 0 OR i.resultat_code = ANY(CAST(:resultats AS varchar[]))) "
            + "AND (CAST(:du AS date) IS NULL OR i.du >= CAST(:du AS date)) "
            + "AND (CAST(:au AS date) IS NULL OR i.du <= CAST(:au AS date)) "
            + "AND (NOT :enAttente OR i.resultat_code IS NULL) "
            + "AND (NOT :restreintUsagers OR i.patient_id = ANY(CAST(CAST(:usagers AS varchar[]) AS uuid[]))) ";

    public static final String TOTAL = "SELECT count(*) FROM intervention.intervention i " + FILTRES;

    public static final String PAGE = "SELECT " + COLONNES + FILTRES + "ORDER BY i.consignee_le DESC, i.id LIMIT :taille OFFSET :decalage";

    public static final String INTERVENTION = "SELECT " + COLONNES + "WHERE i.locataire_id = :locataire AND i.id = :id";

    public static final String ENTREES = "SELECT rang, nature, datee, le, par, type_code, resultat_code, texte, motif "
            + "FROM intervention.entree WHERE locataire_id = :locataire AND intervention_id = :id ORDER BY rang";

    private InterventionSql() {
    }
}
