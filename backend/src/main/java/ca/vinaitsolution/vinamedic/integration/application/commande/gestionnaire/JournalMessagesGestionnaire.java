package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.evenement.MessageEnException;
import ca.vinaitsolution.vinamedic.integration.domaine.evenement.MessageRejoue;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.RejeuNonJournalise;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;

import java.util.Optional;

/**
 * Trace des messages (sans contenu, ENF-21) : réservation par identifiant de contrôle en tête de l'unité de travail (idempotence
 * MSH-10 même sous concurrence, ENF-07, VM-04), consignation de l'issue et quarantaine chiffrée du contenu d'un message en exception
 * pour son rejeu (EF-21, ADR 0042) ; un message traité n'a plus de contenu conservé.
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

    /**
     * Trace du message, réservée (statut {@code RECU}) ou déjà présente, verrouillée jusqu'à la fin de l'unité de travail : une
     * trace définitive signale un doublon, à acquitter sans retraitement.
     */
    public MessageEntrant reserver(Connecteur connecteur, MessageHl7 message) {
        MessageEntrant recu = new MessageEntrant(new MessageId(outils.generateur().nouveau()), connecteur.locataire(),
                connecteur.id(), issue(message, StatutMessage.RECU, Optional.empty()));
        return messages.reserver(recu).orElse(recu);
    }

    /**
     * Consigne l'issue sur la trace réservée. Un message qui entre en exception est annoncé une fois (MT-08 a), sans aucune donnée
     * du message — pas de nouvelle annonce s'il y était déjà (VM-04b) ; son contenu est mis en quarantaine s'il est rejouable
     * ({@code aConserver} présent), retiré sinon, et toujours retiré d'un message traité. Un rejeu est publié dans la même
     * transaction, pour le journal de configuration (ADR 0013) ; un refus du journal devient {@link RejeuNonJournalise}.
     */
    public void consigner(MessageEntrant trace, MessageEntrant.Reception issue, Optional<String> aConserver,
                          Optional<Acteur> rejouePar) {
        messages.enregistrer(new MessageEntrant(trace.id(), trace.locataire(), trace.connecteur(), issue));
        aConserver.filter(contenu -> issue.statut() == StatutMessage.EXCEPTION).ifPresentOrElse(
                contenu -> quarantaine.conserver(trace.locataire(), trace.id(), contenu),
                () -> quarantaine.retirer(trace.locataire(), trace.id()));
        if (issue.statut() == StatutMessage.EXCEPTION && trace.reception().statut() != StatutMessage.EXCEPTION) {
            outils.publicateur().publier(new MessageEnException(trace.locataire(), trace.connecteur().valeur()));
        }
        rejouePar.ifPresent(acteur -> journaliserLeRejeu(trace, issue, acteur));
    }

    /**
     * Seul le refus de l'entrée par le journal (règle métier, ou valeur que ses objets valeur rejettent) devient
     * {@link RejeuNonJournalise}, cause chaînée ; une panne (base indisponible, transaction annulée) remonte telle quelle, pour être
     * rendue en 500 ou en AR et journalisée une seule fois par le traitement global des erreurs.
     */
    private void journaliserLeRejeu(MessageEntrant trace, MessageEntrant.Reception issue, Acteur acteur) {
        try {
            outils.publicateur().publier(new MessageRejoue(trace.locataire(), trace.id().valeur(), acteur.sujet(),
                    issue.statut().name()));
        } catch (RegleMetierViolee | IllegalArgumentException refus) {
            throw new RejeuNonJournalise(refus);
        }
    }

    public MessageEntrant.Reception issue(MessageHl7 message, StatutMessage statut, Optional<String> motif) {
        return new MessageEntrant.Reception(message.controle(), message.evenement(), statut, motif, outils.horloge().maintenant());
    }
}
