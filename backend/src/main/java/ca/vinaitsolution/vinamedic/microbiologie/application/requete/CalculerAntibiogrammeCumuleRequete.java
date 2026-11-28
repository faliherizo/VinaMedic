package ca.vinaitsolution.vinamedic.microbiologie.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.FiltresCumul;

import java.util.Objects;

/** Antibiogramme cumulé du tenant selon ces filtres (VM-14). */
public record CalculerAntibiogrammeCumuleRequete(LocataireId locataire, FiltresCumul filtres) {

    public CalculerAntibiogrammeCumuleRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(filtres, "filtres");
    }
}
