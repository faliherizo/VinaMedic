package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/** Ce que demande un calcul de consommation : période, population (filtres) et axes de ventilation. */
public record DemandeConsommation(PeriodeConsommation periode, FiltresConsommation filtres, Set<AxeRegroupement> axes) {

    public DemandeConsommation {
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(filtres, "filtres");
        axes = axes.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(axes));
    }
}
