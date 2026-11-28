package ca.vinaitsolution.vinamedic.microbiologie.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Valeurs proposées aux filtres de l'antibiogramme cumulé du tenant (VM-14). */
public record LireOptionsCumulRequete(LocataireId locataire) {

    public LireOptionsCumulRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
