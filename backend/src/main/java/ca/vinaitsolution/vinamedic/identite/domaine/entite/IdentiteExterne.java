package ca.vinaitsolution.vinamedic.identite.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.ReferenceExterne;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;

import java.util.Objects;

/** Rattachement d'une identité externe à un compte ; un compte peut en avoir plusieurs, une identité n'a qu'un compte (ADR 0036). */
public record IdentiteExterne(IdentiteExterneId id, LocataireId locataire, UtilisateurId utilisateur, ReferenceExterne reference) {

    public IdentiteExterne {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(utilisateur, "utilisateur");
        Objects.requireNonNull(reference, "reference");
    }
}
