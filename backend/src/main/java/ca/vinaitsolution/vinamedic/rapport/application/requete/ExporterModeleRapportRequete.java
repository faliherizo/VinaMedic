package ca.vinaitsolution.vinamedic.rapport.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;

import java.util.Objects;

/** Export d'un rapport préconfiguré (EF-05, EF-06 ; VM-15b) dans un format et la langue de la personne. */
public record ExporterModeleRapportRequete(LocataireId locataire, ModeleRapportId id, String format, String langue) {

    public ExporterModeleRapportRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(langue, "langue");
    }
}
