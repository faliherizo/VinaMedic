package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql;

import ca.vinaitsolution.vinamedic.parcours.application.critere.ChampTriSejour;

import java.util.Map;

/**
 * Liste des séjours d'une installation (ST-16 a, règle 6) : filtres facultatifs ajoutés depuis des fragments fixes, tri sur liste
 * blanche ; paramètres nommés seulement (aucune valeur reçue n'est concaténée).
 */
public final class SejoursInstallationSql {

    /** Durée en jours entiers : sortie, ou {@code :maintenant} pour un séjour en cours, moins l'admission. */
    static final String DUREE = "FLOOR(EXTRACT(EPOCH FROM (COALESCE(s.sorti_le, :maintenant) - s.admis_le)) / 86400)";
    static final String BASE = " FROM parcours.sejour s WHERE s.locataire_id = :locataire AND s.installation_id = :installation AND s.annule_le IS NULL"
            + " AND s.admis_le >= :debut AND s.admis_le < :fin";
    public static final String FILTRE_SPECIALITE = " AND s.specialite_code = :specialite";
    public static final String FILTRE_MEDECIN = " AND s.medecin_code = :medecin";
    public static final String FILTRE_DUREE_MINIMALE = " AND " + DUREE + " >= :dureeMinimale";
    public static final String FILTRE_DUREE_MAXIMALE = " AND " + DUREE + " <= :dureeMaximale";
    public static final String FILTRE_RAISON = " AND s.raison_code = :raison";
    public static final String FILTRE_SEXE = " AND s.sexe_code = :sexe";
    public static final String FILTRE_AGE_MINIMAL = " AND s.age_admission >= :ageMinimal";
    public static final String FILTRE_AGE_MAXIMAL = " AND s.age_admission <= :ageMaximal";
    public static final String SELECTION = "SELECT s.id, s.patient_id, s.numero_visite, s.admis_le, s.sorti_le, " + DUREE + " AS duree_jours, "
            + "s.medecin_code, s.medecin_nom, s.specialite_systeme, s.specialite_code, s.raison_systeme, s.raison_code, s.sexe_code, s.age_admission"
            + BASE;
    public static final String DENOMBREMENT = "SELECT count(*)" + BASE;
    public static final String PAGE = " LIMIT :limite OFFSET :decalage";
    private static final Map<ChampTriSejour, String> TRIS = Map.of(ChampTriSejour.ADMISSION, "s.admis_le",
            ChampTriSejour.DUREE, "duree_jours", ChampTriSejour.SPECIALITE, "s.specialite_code", ChampTriSejour.MEDECIN, "s.medecin_nom",
            ChampTriSejour.AGE, "s.age_admission", ChampTriSejour.RAISON, "s.raison_code");

    private SejoursInstallationSql() {
    }

    /** Clause de tri ; l'identifiant départage les égalités pour une pagination stable. */
    public static String tri(ChampTriSejour champ, boolean estDescendant) {
        String sens = estDescendant ? " DESC NULLS LAST" : " ASC NULLS LAST";
        return " ORDER BY " + TRIS.get(champ) + sens + ", s.id";
    }
}
