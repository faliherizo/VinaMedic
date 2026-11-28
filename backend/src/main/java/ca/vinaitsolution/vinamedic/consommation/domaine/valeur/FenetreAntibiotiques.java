package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.List;
import java.util.Objects;

/** Antibiotiques d'une fenêtre (EF-26) : jours de la fenêtre, LOT (jours avec au moins un antimicrobien), molécules par code. */
public record FenetreAntibiotiques(Jours jours, long lot, List<MoleculeFenetre> molecules) {

    public FenetreAntibiotiques {
        Objects.requireNonNull(jours, "jours");
        molecules = List.copyOf(molecules);
    }
}
