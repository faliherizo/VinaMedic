package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql;

/**
 * Lectures des administrations (CQRS, ADR 0003) : requêtes paramétrées, deux par page (page et total), servies par l'index
 * {@code (locataire_id, patient_id, administree_le DESC, id DESC)} ; la clôture d'une ligne se lit par l'index unique
 * {@code (locataire_id, cloture_id)}. Une ligne « annulation » n'est jamais listée : elle marque la ligne qu'elle clôt.
 */
public final class AdministrationSql {

    /** Lignes reçues d'un usager sur une période (jours inclus), hors annulations. */
    private static final String DU_PATIENT = "FROM pharmacie.administration a WHERE a.locataire_id = :locataire "
            + "AND a.patient_id = :patient AND a.action <> 'ANNULATION' AND a.jour BETWEEN :du AND :au ";

    /** Les mêmes, en vigueur seulement (aucune ligne ne les clôt). */
    private static final String EN_VIGUEUR = DU_PATIENT + "AND NOT EXISTS (SELECT 1 FROM pharmacie.administration c "
            + "WHERE c.locataire_id = a.locataire_id AND c.cloture_id = a.id) ";

    public static final String TOTAL_DU_PATIENT = "SELECT count(*) " + DU_PATIENT;

    /** Page de l'écran, la plus récente d'abord, avec la molécule et la nature de la ligne qui la clôt (état). */
    public static final String PAGE_DU_PATIENT = "SELECT a.id, a.antimicrobien_id, m.code, m.abreviation, m.libelle_fr, "
            + "m.libelle_en, a.quantite, a.unite, a.voie, a.administree_le, a.jour, a.frequence, a.ordonnance_source, "
            + "a.identifiant_source, a.sejour_id, a.recue_le, (SELECT c.action FROM pharmacie.administration c "
            + "WHERE c.locataire_id = a.locataire_id AND c.cloture_id = a.id) AS action_cloture "
            + "FROM pharmacie.administration a JOIN pharmacie.antimicrobien m ON m.locataire_id = a.locataire_id "
            + "AND m.id = a.antimicrobien_id WHERE a.locataire_id = :locataire AND a.patient_id = :patient "
            + "AND a.action <> 'ANNULATION' AND a.jour BETWEEN :du AND :au "
            + "ORDER BY a.administree_le DESC, a.id DESC LIMIT :taille OFFSET :decalage";

    public static final String TOTAL_EN_VIGUEUR = "SELECT count(*) " + EN_VIGUEUR;

    /** Port publié : administrations en vigueur, dans l'ordre chronologique. */
    public static final String PAGE_EN_VIGUEUR = "SELECT a.id, a.sejour_id, a.antimicrobien_code, a.quantite, a.unite, a.voie, "
            + "a.administree_le, a.jour, a.frequence " + EN_VIGUEUR + "ORDER BY a.administree_le, a.id LIMIT :taille OFFSET :decalage";

    private static final String GROUPES = "SELECT a.jour, a.antimicrobien_code, a.voie, a.unite, sum(a.quantite) AS quantite_totale, "
            + "count(*) AS nombre " + EN_VIGUEUR + "GROUP BY a.jour, a.antimicrobien_code, a.voie, a.unite ";

    public static final String TOTAL_PAR_JOUR = "SELECT count(*) FROM (" + GROUPES + ") g";

    /** Port publié : consommation au jour près, jour × molécule × voie × unité. */
    public static final String PAGE_PAR_JOUR = GROUPES + "ORDER BY a.jour, a.antimicrobien_code, a.voie, a.unite "
            + "LIMIT :taille OFFSET :decalage";

    private AdministrationSql() {
    }
}
