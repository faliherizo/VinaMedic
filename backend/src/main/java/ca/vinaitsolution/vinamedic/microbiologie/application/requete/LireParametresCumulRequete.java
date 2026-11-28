package ca.vinaitsolution.vinamedic.microbiologie.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Paramètres de l'antibiogramme cumulé du tenant (VM-14). */
public record LireParametresCumulRequete(LocataireId locataire) {

    public LireParametresCumulRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
