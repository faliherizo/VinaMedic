package ca.vinaitsolution.vinamedic.rapport.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;

import java.util.Objects;

/** Exécution d'un rapport préconfiguré (EF-05) dans la langue de la personne. */
public record ExecuterModeleRapportRequete(LocataireId locataire, ModeleRapportId id, String langue) {

    public ExecuterModeleRapportRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(langue, "langue");
    }
}
