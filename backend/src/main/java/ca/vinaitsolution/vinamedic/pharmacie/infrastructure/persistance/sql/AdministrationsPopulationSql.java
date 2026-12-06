package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql;

/**
 * Lectures publiées au calcul de la consommation (VM-07, ADR 0047) : administrations en vigueur d'une période, de la population
 * (index {@code administration_jour_ix (locataire_id, jour)}) ou d'un usager (index {@code administration_patient_jour_ix}) ; la
 * clôture se lit par l'index unique {@code administration_cloture_uk}. Chaque lecture demande {@code :limite} lignes (la limite
 * de l'appelant + 1, pour savoir si elle est dépassée).
 */
public final class AdministrationsPopulationSql {

    private static final String COLONNES = "SELECT a.patient_id, a.sejour_id, a.antimicrobien_code, a.quantite, a.unite, a.voie, "
            + "a.administree_le, a.jour, a.prescripteur_source, a.prescripteur_nom FROM pharmacie.administration a "
            + "WHERE a.locataire_id = :locataire ";

    private static final String EN_VIGUEUR = "AND a.action <> 'ANNULATION' AND a.jour BETWEEN :du AND :au "
            + "AND NOT EXISTS (SELECT 1 FROM pharmacie.administration c WHERE c.locataire_id = a.locataire_id "
            + "AND c.cloture_id = a.id) ";

    private static final String ORDRE = "ORDER BY a.administree_le, a.id LIMIT :limite";

    /** Population entière de la période, tous codes. */
    public static final String POPULATION = COLONNES + EN_VIGUEUR + ORDRE;

    /** Population de la période, restreinte aux codes {@code :codes}. */
    public static final String POPULATION_DES_CODES = COLONNES + EN_VIGUEUR + "AND a.antimicrobien_code IN (:codes) " + ORDRE;

    /** Un usager sur la période. */
    public static final String DU_PATIENT = COLONNES + "AND a.patient_id = :patient " + EN_VIGUEUR + ORDRE;

    private AdministrationsPopulationSql() {
    }
}
