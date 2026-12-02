package ca.vinaitsolution.vinamedic.rapport.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;

import java.util.Map;
import java.util.Objects;

/** Crée un modèle de rapport (EF-05) : code, libellés et saisie du rapport. */
public record CreerModeleRapportCommande(LocataireId locataire, String code, Map<String, String> libelles,
                                         SaisieRapportValidator.Saisie saisie, Acteur auteur) {

    public CreerModeleRapportCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(auteur, "auteur");
    }
}
