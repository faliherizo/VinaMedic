package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql;

/**
 * Lectures et écriture conditionnelle des cas chirurgicaux (VM-11) en SQL paramétré : filtrées par tenant (la RLS reste le second
 * rideau), triées de façon stable, bornées.
 */
public final class ProphylaxieSql {

    private static final String COLONNES = "SELECT id, patient_id, type_code, incision_le, fin_le, source, saisie_par, saisie_le, "
            + "annulee_le, motif_annulation, version FROM decision.chirurgie ";

    private static final String FILTRES = "WHERE locataire_id = :locataire "
            + "AND (CAST(:patient AS uuid) IS NULL OR patient_id = :patient) "
            + "AND (CAST(:du AS date) IS NULL OR incision_le >= CAST(:du AS date)) "
            + "AND (CAST(:au AS date) IS NULL OR incision_le < CAST(:au AS date) + 1) ";

    public static final String TOTAL = "SELECT count(*) FROM decision.chirurgie " + FILTRES;

    public static final String PAGE = COLONNES + FILTRES + "ORDER BY incision_le DESC, id LIMIT :taille OFFSET :decalage";

    public static final String PAR_ID = COLONNES + "WHERE locataire_id = :locataire AND id = :id";

    /** Chirurgies non annulées d'un usager dans la fenêtre, les plus récentes. */
    public static final String RECENTES = "SELECT id, type_code, incision_le, fin_le FROM decision.chirurgie "
            + "WHERE locataire_id = :locataire AND patient_id = :patient AND annulee_le IS NULL "
            + "AND incision_le >= CAST(:du AS date) AND incision_le < CAST(:au AS date) + 1 "
            + "ORDER BY incision_le DESC, id LIMIT :limite";

    /** Chirurgies non annulées d'une période, par incision croissante ; une de plus que la limite signale un dépassement. */
    public static final String PERIODE = "SELECT id, patient_id, type_code, incision_le, fin_le FROM decision.chirurgie "
            + "WHERE locataire_id = :locataire AND annulee_le IS NULL "
            + "AND incision_le >= CAST(:du AS date) AND incision_le < CAST(:au AS date) + 1 "
            + "ORDER BY incision_le, id LIMIT :limite";

    public static final String ANNULATION = "UPDATE decision.chirurgie SET annulee_le = :le, annulee_par = :auteur, "
            + "motif_annulation = :motif, version = :version, modifie_par = :auteur, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionLue AND annulee_le IS NULL";

    public static final String REVISION_COURANTE = "SELECT version, modifie_par, (extract(epoch FROM modifie_le) * 1000)::bigint "
            + "FROM decision.chirurgie WHERE locataire_id = :locataire AND id = :id";

    private ProphylaxieSql() {
    }
}
