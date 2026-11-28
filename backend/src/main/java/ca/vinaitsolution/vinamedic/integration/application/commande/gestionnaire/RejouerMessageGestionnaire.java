package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.integration.application.commande.RejouerMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.MessageIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.MessageNonRejouable;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.service.AnalyseurHl7;

/**
 * Rejoue un message en quarantaine (EF-21, ADR 0042), typiquement après l'ajout d'une correspondance : il est retraité tel que
 * reçu (même MSH-10) par la réception courante ; sa trace passe à l'issue obtenue et son contenu est effacé s'il est traité. Le
 * rejeu est une action d'administration des interfaces journalisée (journal de configuration) ; la commande ne porte que
 * l'identifiant du message, jamais son contenu.
 */
public class RejouerMessageGestionnaire {

    private final MessageRepository messages;
    private final QuarantaineRepository quarantaine;
    private final ConnecteurRepository connecteurs;
    private final RecevoirMessageGestionnaire reception;

    public RejouerMessageGestionnaire(MessageRepository messages, QuarantaineRepository quarantaine,
                                      ConnecteurRepository connecteurs, RecevoirMessageGestionnaire reception) {
        this.messages = messages;
        this.quarantaine = quarantaine;
        this.connecteurs = connecteurs;
        this.reception = reception;
    }

    @ModificationConfiguration(domaine = "integration.message.rejouer", objet = "message")
    public ReceptionVue traiter(RejouerMessageCommande commande) {
        MessageEntrant trace = messages.parId(commande.locataire(), commande.message()).orElseThrow(MessageIntrouvable::new);
        if (trace.estDefinitif()) {
            throw MessageNonRejouable.dejaTraite();
        }
        String contenu = quarantaine.contenu(commande.locataire(), trace.id()).orElseThrow(MessageNonRejouable::contenuAbsent);
        Connecteur connecteur = connecteurs.charger(commande.locataire(), trace.connecteur())
                .orElseThrow(ConnecteurIntrouvable::new);
        connecteur.exigerActif();
        return reception.appliquer(connecteur, AnalyseurHl7.analyser(contenu), contenu);
    }
}
