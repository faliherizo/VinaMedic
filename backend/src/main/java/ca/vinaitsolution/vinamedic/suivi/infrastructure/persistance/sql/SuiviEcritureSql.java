package ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.sql;

/**
 * Écritures conditionnelles du module suivi (ADR 0040) : {@code WHERE version = :versionLue} ; 0 ligne modifiée ⇒ la révision
 * courante est relue pour nommer son auteur. Paramètres nommés seulement.
 */
public final class SuiviEcritureSql {

    public static final String RENOMMER_LISTE = "UPDATE suivi.liste_travail SET nom = :nom, version = :version, modifie_par = :auteur, "
            + "modifie_le = :le WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";
    public static final String REVISION_LISTE = "SELECT version, modifie_par, modifie_le FROM suivi.liste_travail "
            + "WHERE locataire_id = :locataire AND id = :id";

    public static final String MODIFIER_ENTREE = "UPDATE suivi.entree_liste SET est_retiree = :estRetiree, annotation = :annotation, "
            + "version = :version, modifie_par = :auteur, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND liste_id = :liste AND patient_id = :patient AND version = :versionLue";
    public static final String REVISION_ENTREE = "SELECT version, modifie_par, modifie_le FROM suivi.entree_liste "
            + "WHERE locataire_id = :locataire AND liste_id = :liste AND patient_id = :patient";

    public static final String TRANSFERER_SUIVI = "UPDATE suivi.suivi_usager SET responsable = :responsable, depuis = :depuis, "
            + "version = :version, modifie_par = :auteur, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND patient_id = :patient AND version = :versionLue";
    public static final String REVISION_SUIVI = "SELECT version, modifie_par, modifie_le FROM suivi.suivi_usager "
            + "WHERE locataire_id = :locataire AND patient_id = :patient";

    /** Verrou consultatif de transaction des créations de listes d'un tenant (borne de 200 listes sûre en concurrence). */
    public static final String VERROU_LISTES_DU_TENANT = "SELECT pg_advisory_xact_lock(hashtext(:cle))";
    /** Verrou de la ligne de la liste pendant un ajout d'entrée (borne de 500 entrées sûre en concurrence). */
    public static final String VERROU_LISTE = "SELECT id FROM suivi.liste_travail WHERE locataire_id = :locataire AND id = :id FOR UPDATE";

    private SuiviEcritureSql() {
    }
}
