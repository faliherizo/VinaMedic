package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.integration.domaine.evenement.MessageEnException;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;

import java.util.Optional;

/**
 * Trace des messages : idempotence par identifiant de contrôle, consignation de l'issue (sans contenu, ENF-021) et quarantaine
 * du contenu d'un message en exception, pour son rejeu (EF-21, ADR 0042) ; un message traité n'a plus de contenu conservé.
 */
public class JournalMessagesGestionnaire {

    private final MessageRepository messages;
    private final QuarantaineRepository quarantaine;
    private final Outils outils;

    public JournalMessagesGestionnaire(MessageRepository messages, QuarantaineRepository quarantaine, Outils outils) {
        this.messages = messages;
        this.quarantaine = quarantaine;
        this.outils = outils;
    }

    /** Identifiants, horloge et publication injectés. */
    public record Outils(GenerateurIdentifiant generateur, Horloge horloge, PublicateurEvenements publicateur) {
    }

    /** Le message de cet identifiant de contrôle a-t-il déjà été appliqué ou acquitté (doublon, CA-2) ? */
    public Optional<MessageEntrant> definitif(LocataireId locataire, Connecteur connecteur, String controle) {
        return messages.parControle(locataire, connecteur.id(), controle).filter(MessageEntrant::estDefinitif);
    }

    /**
     * Consigne l'issue ; un message en exception est annoncé (MT-08 a) sans aucune donnée du message et son contenu est mis en
     * quarantaine, celui d'un message traité en est retiré.
     */
    public MessageId consigner(Connecteur connecteur, MessageEntrant.Reception issue, String contenu) {
        MessageId id = messages.parControle(connecteur.locataire(), connecteur.id(), issue.controle())
                .map(MessageEntrant::id).orElseGet(() -> new MessageId(outils.generateur().nouveau()));
        messages.enregistrer(new MessageEntrant(id, connecteur.locataire(), connecteur.id(), issue));
        if (issue.statut() == StatutMessage.EXCEPTION) {
            quarantaine.conserver(connecteur.locataire(), id, contenu);
            outils.publicateur().publier(new MessageEnException(connecteur.locataire(), connecteur.id().valeur()));
        } else {
            quarantaine.retirer(connecteur.locataire(), id);
        }
        return id;
    }

    public MessageEntrant.Reception issue(String controle, String evenement, StatutMessage statut, Optional<String> motif) {
        return new MessageEntrant.Reception(controle, evenement, statut, motif, outils.horloge().maintenant());
    }
}
