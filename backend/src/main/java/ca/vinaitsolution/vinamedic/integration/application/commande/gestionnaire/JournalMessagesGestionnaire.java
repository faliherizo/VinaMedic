package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.integration.domaine.evenement.MessageEnException;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;

import java.util.Optional;

/** Trace des messages : idempotence par identifiant de contrôle, consignation de l'issue (sans contenu, ENF-021). */
public class JournalMessagesGestionnaire {

    private final PublicateurEvenements publicateur;

    private final MessageRepository messages;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;

    public JournalMessagesGestionnaire(MessageRepository messages, GenerateurIdentifiant generateur, Horloge horloge,
                                       PublicateurEvenements publicateur) {
        this.publicateur = publicateur;
        this.messages = messages;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    /** Le message de cet identifiant de contrôle a-t-il déjà été appliqué ou acquitté (doublon, CA-2) ? */
    public Optional<MessageEntrant> definitif(LocataireId locataire, Connecteur connecteur, String controle) {
        return messages.parControle(locataire, connecteur.id(), controle).filter(MessageEntrant::estDefinitif);
    }

    /** Consigne l'issue ; un message en exception est annoncé (MT-08 a) sans aucune donnée du message. */
    public void consigner(Connecteur connecteur, MessageEntrant.Reception issue) {
        MessageId id = messages.parControle(connecteur.locataire(), connecteur.id(), issue.controle())
                .map(MessageEntrant::id).orElseGet(() -> new MessageId(generateur.nouveau()));
        messages.enregistrer(new MessageEntrant(id, connecteur.locataire(), connecteur.id(), issue));
        if (issue.statut() == StatutMessage.EXCEPTION) {
            publicateur.publier(new MessageEnException(connecteur.locataire(), connecteur.id().valeur()));
        }
    }

    public MessageEntrant.Reception issue(String controle, String evenement, StatutMessage statut, Optional<String> motif) {
        return new MessageEntrant.Reception(controle, evenement, statut, motif, horloge.maintenant());
    }
}
