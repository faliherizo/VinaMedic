package ca.vinaitsolution.vinamedic.microbiologie.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;

import java.util.Objects;

/** Antibiogramme cumulé du tenant selon ces filtres (VM-14). */
public record CalculerAntibiogrammeCumuleRequete(LocataireId locataire, CriteresCumul filtres) {

    public CalculerAntibiogrammeCumuleRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(filtres, "filtres");
    }
}
