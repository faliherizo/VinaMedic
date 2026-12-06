package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql;

/**
 * Séjours publiés aux listes de travail (VM-09) : localisation = unité du dernier mouvement effectif autre qu'une sortie (ordre
 * {@code debut, rang}), vide après la sortie ; {@code sorti_le} est la sortie effective projetée par l'agrégat. Paramètres nommés
 * seulement ; les identifiants arrivent validés par l'adaptateur.
 */
public final class SejoursEnCoursSql {

    private static final String COURANT = """
            LEFT JOIN LATERAL (
                SELECT m.unite_id, m.debut FROM parcours.mouvement m
                WHERE m.locataire_id = s.locataire_id AND m.sejour_id = s.id AND m.annule_le IS NULL AND m.nature <> 'SORTIE'
                ORDER BY m.debut DESC, m.rang DESC LIMIT 1) c ON s.sorti_le IS NULL
            """;
    private static final String COLONNES = "SELECT s.id, s.patient_id, s.installation_id, c.unite_id, c.debut AS depuis, s.admis_le, "
            + "s.sorti_le, s.medecin_code, s.medecin_nom, s.specialite_systeme, s.specialite_code, s.raison_systeme, s.raison_code, "
            + "s.sexe_code, s.age_admission FROM parcours.sejour s ";

    public static final String DANS_L_UNITE = COLONNES + COURANT
            + "WHERE s.locataire_id = :locataire AND s.annule_le IS NULL AND s.sorti_le IS NULL AND c.unite_id = :unite ORDER BY s.admis_le, s.id LIMIT :limite";

    /** Usagers distincts seulement (aucune colonne clinique) ; unités en tableau d'UUID textuels validés par l'adaptateur. */
    public static final String USAGERS_DANS_LES_UNITES = "SELECT DISTINCT s.patient_id FROM parcours.sejour s " + COURANT
            + "WHERE s.locataire_id = :locataire AND s.annule_le IS NULL AND s.sorti_le IS NULL "
            + "AND c.unite_id = ANY(string_to_array(:unites, ',')::uuid[]) ORDER BY s.patient_id LIMIT :limite";

    public static final String DE_LA_SPECIALITE = COLONNES + COURANT
            + "WHERE s.locataire_id = :locataire AND s.annule_le IS NULL AND s.sorti_le IS NULL AND s.specialite_code = :specialite "
            + "ORDER BY s.admis_le, s.id LIMIT :limite";

    public static final String DERNIERS = "SELECT * FROM (SELECT DISTINCT ON (s.patient_id) s.id, s.patient_id, s.installation_id, "
            + "c.unite_id, c.debut AS depuis, s.admis_le, s.sorti_le, s.medecin_code, s.medecin_nom, s.specialite_systeme, "
            + "s.specialite_code, s.raison_systeme, s.raison_code, s.sexe_code, s.age_admission FROM parcours.sejour s " + COURANT
            + "WHERE s.locataire_id = :locataire AND s.annule_le IS NULL AND s.patient_id = ANY(string_to_array(:patients, ',')::uuid[]) "
            + "ORDER BY s.patient_id, s.admis_le DESC, s.id) d ORDER BY d.admis_le, d.id";

    public static final String SPECIALITES = "SELECT DISTINCT s.specialite_systeme, s.specialite_code FROM parcours.sejour s "
            + "WHERE s.locataire_id = :locataire AND s.annule_le IS NULL AND s.sorti_le IS NULL AND s.specialite_code IS NOT NULL "
            + "ORDER BY s.specialite_code, s.specialite_systeme LIMIT :limite";

    private SejoursEnCoursSql() {
    }
}
