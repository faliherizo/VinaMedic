package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql;

import ca.vinaitsolution.vinamedic.parcours.application.vue.AxeSejourVue;

import java.util.Map;

/**
 * Ventilation des séjours (ST-16 b) : colonnes de l'axe choisies sur liste blanche, valeurs en paramètres nommés. Patients-jours :
 * jour d'admission compté, jour de sortie non compté, {@code :apres} exclu (mêmes conventions que ST-03 bis).
 */
public final class VentilationSejoursSql {

    private static final Map<AxeSejourVue, String> COLONNES = Map.of(
            AxeSejourVue.SPECIALITE, "s.specialite_systeme AS systeme, s.specialite_code AS code, CAST(NULL AS VARCHAR) AS nom",
            AxeSejourVue.MEDECIN, "s.medecin_systeme AS systeme, s.medecin_code AS code, MAX(s.medecin_nom) AS nom");
    private static final Map<AxeSejourVue, String> PRESENTS = Map.of(
            AxeSejourVue.SPECIALITE, " AND s.specialite_code IS NOT NULL", AxeSejourVue.MEDECIN, " AND s.medecin_code IS NOT NULL");
    private static final Map<AxeSejourVue, String> REGROUPEMENTS = Map.of(
            AxeSejourVue.SPECIALITE, " GROUP BY s.specialite_systeme, s.specialite_code", AxeSejourVue.MEDECIN,
            " GROUP BY s.medecin_systeme, s.medecin_code");
    private static final String JOURS = "COALESCE(SUM(GREATEST(0, LEAST(COALESCE(CAST(s.sorti_le AS date), :apres), :apres) "
            + "- GREATEST(CAST(s.admis_le AS date), :debut))), 0) AS jours";
    private static final String PERIODE = " FROM parcours.sejour s WHERE s.locataire_id = :locataire AND s.installation_id = :installation AND s.annule_le IS NULL "
            + "AND CAST(s.admis_le AS date) < :apres AND (s.sorti_le IS NULL OR CAST(s.sorti_le AS date) > :debut)";

    private VentilationSejoursSql() {
    }

    /** Valeur de l'axe des séjours demandés (une ligne par séjour qui en porte une). */
    public static String valeurs(AxeSejourVue axe) {
        return "SELECT s.id, " + COLONNES.get(axe) + " FROM parcours.sejour s WHERE s.locataire_id = :locataire AND s.id IN (:sejours)"
                + PRESENTS.get(axe) + " GROUP BY s.id" + REGROUPEMENTS.get(axe).replace(" GROUP BY", ",");
    }

    /** Patients-jours par valeur de l'axe. */
    public static String patientsJours(AxeSejourVue axe) {
        return "SELECT " + COLONNES.get(axe) + ", " + JOURS + PERIODE + PRESENTS.get(axe) + REGROUPEMENTS.get(axe);
    }
}
