package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql;

/**
 * Lectures du module {@code decision} en SQL paramétré (CQRS, ADR 0003) : filtrées par tenant (la RLS reste le second rideau),
 * paginées, triées de façon stable.
 */
public final class DecisionSql {

    private static final String COLONNES_ALERTE = "a.id, a.patient_id, a.regle_id, r.code AS regle_code, r.libelle_fr, r.libelle_en, "
            + "a.version_regle, a.strategie, a.nature, a.priorite_code, a.priorite_rang, a.etat, a.reportee_au, a.motif_code, "
            + "a.motif_arguments::text AS motif_arguments, a.suggestion_fr, a.suggestion_en, "
            + "(a.etat = 'NOUVELLE' AND a.nouvelle_du = :jour) AS est_nouvelle_du_jour, a.emise_le, a.constate_le, a.version "
            + "FROM decision.alerte a JOIN decision.regle r ON r.locataire_id = a.locataire_id AND r.id = a.regle_id ";

    /** Filtres combinés (VM-26) : un tableau vide ne restreint rien ; valeurs d'un filtre en OU, filtres en ET. */
    private static final String FILTRES_ALERTES = "WHERE a.locataire_id = :locataire "
            + "AND (cardinality(CAST(:etats AS varchar[])) = 0 OR a.etat = ANY(CAST(:etats AS varchar[]))) "
            + "AND (cardinality(CAST(:priorites AS varchar[])) = 0 OR a.priorite_code = ANY(CAST(:priorites AS varchar[]))) "
            + "AND (cardinality(CAST(:regles AS varchar[])) = 0 OR a.regle_id IN (SELECT rf.id FROM decision.regle rf "
            + "WHERE rf.locataire_id = a.locataire_id AND rf.code = ANY(CAST(:regles AS varchar[])))) "
            + "AND (NOT :nouvellesDuJour OR (a.etat = 'NOUVELLE' AND a.nouvelle_du = :jour)) "
            + "AND (CAST(:patient AS uuid) IS NULL OR a.patient_id = :patient) "
            + "AND (NOT :restreintUsagers OR a.patient_id = ANY(CAST(CAST(:usagers AS varchar[]) AS uuid[]))) ";

    public static final String TOTAL_ALERTES = "SELECT count(*) FROM decision.alerte a " + FILTRES_ALERTES;

    public static final String PAGE_ALERTES = "SELECT " + COLONNES_ALERTE + FILTRES_ALERTES
            + "ORDER BY a.priorite_rang, a.constate_le DESC, a.id LIMIT :taille OFFSET :decalage";

    public static final String ALERTE = "SELECT " + COLONNES_ALERTE + "WHERE a.locataire_id = :locataire AND a.id = :id";

    private static final String OUVERTES = "WHERE a.locataire_id = :locataire AND a.patient_id = :patient "
            + "AND a.etat IN ('NOUVELLE', 'VUE', 'REPORTEE') ";

    public static final String TOTAL_OUVERTES = "SELECT count(*) FROM decision.alerte a " + OUVERTES;

    public static final String PAGE_OUVERTES = "SELECT " + COLONNES_ALERTE + OUVERTES
            + "ORDER BY a.priorite_rang, a.constate_le DESC, a.id LIMIT :taille OFFSET :decalage";

    public static final String TOTAL_REGLES = "SELECT count(*) FROM decision.regle WHERE locataire_id = :locataire";

    public static final String PAGE_REGLES = "SELECT id, code, libelle_fr, libelle_en, version FROM decision.regle "
            + "WHERE locataire_id = :locataire ORDER BY code LIMIT :taille OFFSET :decalage";

    public static final String CODES_REGLES = "SELECT id, code, libelle_fr, libelle_en, version FROM decision.regle "
            + "WHERE locataire_id = :locataire ORDER BY code LIMIT :limite";

    public static final String REGLE = "SELECT id, code, libelle_fr, libelle_en, version FROM decision.regle "
            + "WHERE locataire_id = :locataire AND id = :id";

    public static final String VERSIONS = "SELECT regle_id, numero, strategie, parametres::text AS parametres, priorite_code, "
            + "effet_du, suggestion_fr, suggestion_en, delai_rearmement_jours, est_active, statut, redige_par, redige_le, decide_par, "
            + "decide_le, motif_refus FROM decision.version_regle WHERE locataire_id = :locataire AND regle_id IN (:ids) "
            + "ORDER BY regle_id, numero";

    private DecisionSql() {
    }
}
