package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql;

/**
 * Écritures du module {@code decision} hors insertion : conditionnelles sur la version lue (ADR 0040 ; 0 ligne ⇒ version
 * dépassée ou ressource absente), verrou consultatif de la clé usager × règle (ADR 0048), inscription d'un usager suivi.
 */
public final class DecisionEcritureSql {

    /** Révision d'une règle : verrouille sa ligne jusqu'à la fin de la transaction. */
    public static final String REVISION_REGLE = "UPDATE decision.regle SET version = :version, modifie_par = :auteur, "
            + "modifie_le = :le WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    /** Révision courante d'une règle (instant en millisecondes), relue sans passer par le contexte de persistance. */
    public static final String REVISION_COURANTE_REGLE = "SELECT version, modifie_par, (extract(epoch FROM modifie_le) * 1000)::bigint "
            + "FROM decision.regle WHERE locataire_id = :locataire AND id = :id";

    /** Décision d'un brouillon, qui ne l'est plus ensuite. */
    public static final String DECISION_VERSION = "UPDATE decision.version_regle SET statut = :statut, decide_par = :par, "
            + "decide_le = :le, motif_refus = :motif WHERE locataire_id = :locataire AND regle_id = :regle AND numero = :numero "
            + "AND statut = 'BROUILLON'";

    /** Nouvel état d'une alerte, sur la version lue. */
    public static final String ETAT_ALERTE = "UPDATE decision.alerte SET version_regle = :versionRegle, strategie = :strategie, "
            + "nature = :nature, priorite_code = :prioriteCode, priorite_rang = :prioriteRang, etat = :etat, "
            + "reportee_au = :reporteeAu, motif_code = :motifCode, motif_arguments = CAST(:motifArguments AS jsonb), "
            + "suggestion_fr = :suggestionFr, suggestion_en = :suggestionEn, nouvelle_du = :nouvelleDu, close_du = :closeDu, "
            + "constate_le = :constateLe, version = :version, modifie_par = :auteur, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    /** Révision courante d'une alerte. */
    public static final String REVISION_COURANTE_ALERTE = "SELECT version, modifie_par, (extract(epoch FROM modifie_le) * 1000)::bigint "
            + "FROM decision.alerte WHERE locataire_id = :locataire AND id = :id";

    /** Verrou de transaction sur la clé usager × règle : deux évaluations simultanées de la même clé se suivent. */
    public static final String VERROU_CLE = "SELECT pg_advisory_xact_lock(hashtextextended(:cle, 0))";

    /** Ligne ajoutée à l'historique d'une alerte (ajout seul). */
    public static final String TRANSITION = "INSERT INTO decision.historique_alerte (locataire_id, alerte_id, rang, etat, le, par, "
            + "reportee_au, motif) VALUES (:locataire, :alerte, :rang, :etat, :le, :par, :reporteeAu, :motif)";

    /** Lignes de l'historique d'une alerte (rang de la suivante). */
    public static final String NOMBRE_TRANSITIONS = "SELECT count(*)::int FROM decision.historique_alerte "
            + "WHERE locataire_id = :locataire AND alerte_id = :id";

    /** Jour de la dernière clôture de la clé. */
    public static final String DERNIERE_CLOTURE = "SELECT max(close_du) FROM decision.alerte WHERE locataire_id = :locataire "
            + "AND patient_id = :patient AND regle_id = :regle AND close_du IS NOT NULL";

    /** Inscription (ou avance du jour) d'un usager suivi ; un jour plus ancien que le dernier ne le recule pas. */
    public static final String SUIVRE = "INSERT INTO decision.usager_suivi (locataire_id, patient_id, dernier_jour) "
            + "VALUES (:locataire, :patient, :jour) ON CONFLICT (locataire_id, patient_id) DO UPDATE SET dernier_jour = "
            + "GREATEST(decision.usager_suivi.dernier_jour, EXCLUDED.dernier_jour)";

    private DecisionEcritureSql() {
    }
}
