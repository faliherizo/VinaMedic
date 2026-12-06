package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

/**
 * Dimension de ventilation d'un calcul (EF-08). Ensemble fermé du calcul, défini par le code comme ses formules, et non une
 * donnée du tenant (ADR 0005) : les valeurs de chaque dimension, elles, sont des données.
 */
public enum AxeRegroupement {
    INSTALLATION, UNITE, MOLECULE, CLASSE_ATC, VOIE, MEDECIN;

    static final String INVALIDE = "consommation.regroupement.invalide";

    /** Axes nommés ; un nom inconnu est refusé sur le champ {@code regrouperPar}. */
    public static Set<AxeRegroupement> lire(Collection<String> noms) {
        Set<AxeRegroupement> axes = EnumSet.noneOf(AxeRegroupement.class);
        for (String nom : noms) {
            axes.add(Arrays.stream(values()).filter(axe -> axe.name().equals(nom)).findFirst()
                    .orElseThrow(() -> ValidationEchouee.surLeChamp("regrouperPar", INVALIDE)));
        }
        return axes;
    }

    /** Ventilation par lieux seulement : chaque lieu de la population apparaît, même sans consommation. */
    public static boolean sontDesLieux(Set<AxeRegroupement> axes) {
        return !axes.isEmpty() && EnumSet.of(INSTALLATION, UNITE).containsAll(axes);
    }
}
