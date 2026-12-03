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

    /**
     * Nouvel état d'une alerte, sur la version lue (ADR 0040). Les colonnes du constat n'y figurent pas : une action d'une personne
     * n'efface jamais un constat enregistré depuis sa lecture.
     */
    public static final String ETAT_ALERTE = "UPDATE decision.alerte SET etat = :etat, reportee_au = :reporteeAu, "
            + "nouvelle_du = :nouvelleDu, close_du = :closeDu, version = :version, modifie_par = :auteur, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    /**
     * Constat du dépistage sur une alerte ouverte, sous le verrou de sa clé (ADR 0048) : émission actualisée sans condition de
     * version, ni avance de révision ; seul le dépistage écrit ces colonnes.
     */
    public static final String CONSTAT_ALERTE = "UPDATE decision.alerte SET version_regle = :versionRegle, strategie = :strategie, "
            + "nature = :nature, priorite_code = :prioriteCode, priorite_rang = :prioriteRang, motif_code = :motifCode, "
            + "motif_arguments = CAST(:motifArguments AS jsonb), suggestion_fr = :suggestionFr, suggestion_en = :suggestionEn, "
            + "constate_le = :constateLe WHERE locataire_id = :locataire AND id = :id";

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

    /**
     * Une réinscription d'un usager déjà inscrit l'avance (séquence), le rend dû et remet ses essais à zéro ; sa réservation éventuelle
     * reste : le dépistage en cours, voyant la séquence changée, le libère au lieu de le retirer.
     */
    private static final String REINSCRIPTION = " ON CONFLICT (locataire_id, patient_id) DO UPDATE SET cause = EXCLUDED.cause, "
            + "inscrit_le = EXCLUDED.inscrit_le, sequence = decision.usager_a_depister.sequence + 1, essais = 0, "
            + "prochain_essai = EXCLUDED.prochain_essai, derniere_erreur = NULL";

    /** Inscription d'un usager à dépister (ADR 0048). */
    public static final String INSCRIRE = "INSERT INTO decision.usager_a_depister (locataire_id, patient_id, cause, inscrit_le, "
            + "prochain_essai) VALUES (:locataire, :patient, :cause, :le, :le)" + REINSCRIPTION;

    /** Usagers suivis dont la dernière donnée est assez récente, inscrits en une écriture. */
    public static final String INSCRIRE_SUIVIS = "INSERT INTO decision.usager_a_depister (locataire_id, patient_id, cause, "
            + "inscrit_le, prochain_essai) SELECT locataire_id, patient_id, CAST(:cause AS varchar), CAST(:le AS timestamptz), "
            + "CAST(:le AS timestamptz) FROM decision.usager_suivi "
            + "WHERE locataire_id = :locataire AND dernier_jour >= :depuis" + REINSCRIPTION;

    /** Usagers d'une alerte reportée échue, inscrits en une écriture (un usager une fois, quel que soit son nombre de reports). */
    public static final String INSCRIRE_REPORTS_ECHUS = "INSERT INTO decision.usager_a_depister (locataire_id, patient_id, cause, "
            + "inscrit_le, prochain_essai) SELECT DISTINCT locataire_id, patient_id, CAST(:cause AS varchar), CAST(:le AS timestamptz), "
            + "CAST(:le AS timestamptz) FROM decision.alerte "
            + "WHERE locataire_id = :locataire AND etat = 'REPORTEE' AND reportee_au <= :jour" + REINSCRIPTION;

    /**
     * Réservation d'un lot d'usagers dus : les lignes déjà verrouillées par une autre instance sont sautées ({@code SKIP LOCKED}),
     * la réservation datée survit à la transaction courte qui la pose. Le lot est une CTE {@code MATERIALIZED}, évaluée une seule
     * fois : jointe en sous-requête, elle pouvait être réévaluée par le plan et réserver plus que le lot.
     */
    public static final String RESERVER = "WITH dus AS MATERIALIZED (SELECT locataire_id, patient_id FROM decision.usager_a_depister "
            + "WHERE locataire_id = :locataire AND prochain_essai <= :maintenant AND essais < :essaisMaximum "
            + "AND (reserve_jusqua IS NULL OR reserve_jusqua <= :maintenant) ORDER BY prochain_essai, patient_id LIMIT :lot "
            + "FOR UPDATE SKIP LOCKED) UPDATE decision.usager_a_depister u SET reserve_jusqua = :jusqua FROM dus "
            + "WHERE u.locataire_id = dus.locataire_id AND u.patient_id = dus.patient_id "
            + "RETURNING u.patient_id, u.cause, u.sequence, u.essais";

    /** Retrait d'un usager dépisté, s'il n'a pas été réinscrit entre-temps. */
    public static final String RETIRER = "DELETE FROM decision.usager_a_depister WHERE locataire_id = :locataire "
            + "AND patient_id = :patient AND sequence = :sequence";

    /** Réservation levée : l'usager réinscrit pendant son dépistage repasse au prochain lot. */
    public static final String LIBERER = "UPDATE decision.usager_a_depister SET reserve_jusqua = NULL "
            + "WHERE locataire_id = :locataire AND patient_id = :patient";

    /** Échec consigné sur l'inscription réservée : essai compté, prochain essai repoussé, réservation levée. */
    public static final String ECHOUER = "UPDATE decision.usager_a_depister SET essais = essais + 1, prochain_essai = :prochain, "
            + "reserve_jusqua = NULL, derniere_erreur = :erreur WHERE locataire_id = :locataire AND patient_id = :patient "
            + "AND sequence = :sequence RETURNING essais";

    /** Profondeur de la boîte d'un tenant. */
    public static final String PROFONDEUR = "SELECT count(*) FROM decision.usager_a_depister WHERE locataire_id = :locataire";

    private DecisionEcritureSql() {
    }
}
