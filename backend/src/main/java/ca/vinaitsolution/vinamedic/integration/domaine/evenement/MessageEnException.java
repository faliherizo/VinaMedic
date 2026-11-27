package ca.vinaitsolution.vinamedic.integration.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/** Un message d'intégration est passé en exception (ST-01, MT-08 a) : connecteur seulement, jamais le contenu du message. */
public record MessageEnException(LocataireId locataire, UUID connecteur) implements EvenementDomaine {

    public MessageEnException {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(connecteur, "connecteur");
    }
}
