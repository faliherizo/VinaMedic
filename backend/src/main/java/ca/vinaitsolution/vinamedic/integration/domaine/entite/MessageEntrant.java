package ca.vinaitsolution.vinamedic.integration.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Trace d'un message reçu (ST-01) : en-tête et issue seulement — aucun contenu (ENF-021). Clé d'idempotence : (tenant,
 * connecteur, identifiant de contrôle MSH-10).
 */
public record MessageEntrant(MessageId id, LocataireId locataire, ConnecteurId connecteur, Reception reception) {

    /** Identifiant de contrôle, événement, issue, motif d'exception éventuel (code stable, sans donnée nominative), date. */
    public record Reception(String controle, String evenement, StatutMessage statut, Optional<String> motif, Instant recuLe) {

        public Reception {
            Objects.requireNonNull(controle, "controle");
            Objects.requireNonNull(evenement, "evenement");
            Objects.requireNonNull(statut, "statut");
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(recuLe, "recuLe");
        }
    }

    public MessageEntrant {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(connecteur, "connecteur");
        Objects.requireNonNull(reception, "reception");
    }

    /** Un message déjà appliqué (ou acquitté) n'est jamais retraité ; un message en exception l'est à son renvoi ou son rejeu. */
    public boolean estDefinitif() {
        return reception.statut() == StatutMessage.TRAITE || reception.statut() == StatutMessage.SANS_EFFET;
    }
}
