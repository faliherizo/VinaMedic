package ca.vinaitsolution.vinamedic.integration.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/**
 * Un message en quarantaine vient d'être rejoué depuis l'écran des exceptions (EF-21, VM-04) ; publié de façon synchrone dans la
 * transaction qui consigne son issue : le journal de configuration le consigne dans cette même transaction (ADR 0013), et un
 * échec du journal annule le rejeu. Types neutres : identifiant du message, sujet de l'acteur, statut obtenu — jamais le contenu.
 */
public record MessageRejoue(LocataireId locataire, UUID message, String acteur, String issue) implements EvenementDomaine {

    public MessageRejoue {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(issue, "issue");
    }
}
