package ca.vinaitsolution.vinamedic.rapport.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Valeurs proposées à un filtre de rapport (VM-15b). */
public record ListerValeursFiltreRequete(LocataireId locataire, String filtre) {

    public ListerValeursFiltreRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(filtre, "filtre");
    }
}
