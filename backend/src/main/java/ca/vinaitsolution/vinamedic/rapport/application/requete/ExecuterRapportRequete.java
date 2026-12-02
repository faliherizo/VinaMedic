package ca.vinaitsolution.vinamedic.rapport.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;

import java.util.Objects;

/** Rapport ad hoc (EF-05) : saisie du rapport et langue des libellés. */
public record ExecuterRapportRequete(LocataireId locataire, SaisieRapportValidator.Saisie saisie, String langue) {

    public ExecuterRapportRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(langue, "langue");
    }
}
