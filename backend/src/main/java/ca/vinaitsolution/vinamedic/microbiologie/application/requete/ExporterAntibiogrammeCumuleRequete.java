package ca.vinaitsolution.vinamedic.microbiologie.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;

import java.util.Objects;
import java.util.Optional;

/** Export de l'antibiogramme cumulé selon ces filtres, au format demandé ({@code csv} ou {@code xlsx}). */
public record ExporterAntibiogrammeCumuleRequete(LocataireId locataire, CriteresCumul filtres, Optional<String> format) {

    public ExporterAntibiogrammeCumuleRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(filtres, "filtres");
        Objects.requireNonNull(format, "format");
    }
}
