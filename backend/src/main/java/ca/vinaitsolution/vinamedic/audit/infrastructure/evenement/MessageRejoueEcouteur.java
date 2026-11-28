package ca.vinaitsolution.vinamedic.audit.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.audit.application.commande.JournaliserModificationCommande;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.JournaliserModificationGestionnaire;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.DomaineConfiguration;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.integration.domaine.evenement.MessageRejoue;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Consigne chaque rejeu d'un message au journal de configuration (EF-21, VM-04), de façon synchrone et dans la transaction qui
 * consigne son issue (ADR 0013) : une erreur ici annule le rejeu. Seuls l'identifiant du message et l'issue sont journalisés.
 */
@Component
public class MessageRejoueEcouteur {

    static final String DOMAINE = "integration.message.rejouer";

    private final JournaliserModificationGestionnaire journal;

    public MessageRejoueEcouteur(JournaliserModificationGestionnaire journal) {
        this.journal = journal;
    }

    @EventListener
    public void consigner(MessageRejoue evenement) {
        SortedMap<String, String> contenu = new TreeMap<>();
        contenu.put("issue", evenement.issue());
        journal.traiter(new JournaliserModificationCommande(evenement.locataire(), new Modification(evenement.acteur(),
                new DomaineConfiguration(DOMAINE), evenement.message().toString(), contenu)));
    }
}
