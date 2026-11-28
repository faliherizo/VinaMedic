package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.Objects;

/** Antibiotiques reçus par un usager avant l'épisode infectieux et pendant son traitement (EF-26). */
public record AntibiotiquesInfection(FenetreInfection fenetre, FenetreAntibiotiques avant, FenetreAntibiotiques pendant) {

    public AntibiotiquesInfection {
        Objects.requireNonNull(fenetre, "fenetre");
        Objects.requireNonNull(avant, "avant");
        Objects.requireNonNull(pendant, "pendant");
    }
}
