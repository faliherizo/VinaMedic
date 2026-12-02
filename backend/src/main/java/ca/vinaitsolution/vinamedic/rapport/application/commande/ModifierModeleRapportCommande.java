package ca.vinaitsolution.vinamedic.rapport.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;

import java.util.Map;
import java.util.Objects;

/** Modifie un modèle de rapport sur la version lue (If-Match) ; le code ne change pas. */
public record ModifierModeleRapportCommande(LocataireId locataire, ModeleRapportId id, Map<String, String> libelles,
                                            SaisieRapportValidator.Saisie saisie, Revue revue) {

    /** Version lue et auteur. */
    public record Revue(VersionAgregat versionLue, Acteur auteur) {
    }

    public ModifierModeleRapportCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(revue, "revue");
    }
}
