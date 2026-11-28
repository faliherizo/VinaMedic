package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.service.AnalyseurHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;

import java.util.Optional;

/**
 * Réception d'un message ADT, ORU ou de pharmacie (ST-01, ST-01 bis, VM-04) : connecteur actif du tenant du jeton (jamais celui du
 * message), analyse, idempotence par MSH-10, application atomique (tout ou rien) ou mise en exception (code stable, visible dans
 * UI-23, contenu en quarantaine chiffrée pour le rejeu), trace sans contenu.
 */
public class RecevoirMessageGestionnaire {

    private final ConnecteurRepository connecteurs;
    private final JournalMessagesGestionnaire journal;
    private final TraitementMessageGestionnaire traitement;
    private final UniteDeTravail uniteDeTravail;

    public RecevoirMessageGestionnaire(ConnecteurRepository connecteurs, JournalMessagesGestionnaire journal,
                                       TraitementMessageGestionnaire traitement, UniteDeTravail uniteDeTravail) {
        this.connecteurs = connecteurs;
        this.journal = journal;
        this.traitement = traitement;
        this.uniteDeTravail = uniteDeTravail;
    }

    public ReceptionVue traiter(RecevoirMessageCommande commande) {
        Connecteur connecteur = connecteurs.parCode(commande.locataire(), new CodeConnecteur(commande.codeConnecteur()))
                .orElseThrow(ConnecteurIntrouvable::new);
        connecteur.exigerActif();
        MessageHl7 message = AnalyseurHl7.analyser(commande.contenu());
        Optional<MessageEntrant> doublon = journal.definitif(commande.locataire(), connecteur, message.controle());
        if (doublon.isPresent()) {
            MessageEntrant.Reception deja = doublon.get().reception();
            return new ReceptionVue(deja.statut().name(), deja.motif(), true);
        }
        return appliquer(connecteur, message, commande.contenu());
    }

    /**
     * Applique un message lisible et non définitif, puis consigne son issue (réception ou rejeu) : trace et quarantaine dans la
     * même unité de travail.
     */
    public ReceptionVue appliquer(Connecteur connecteur, MessageHl7 message, String contenu) {
        MessageEntrant.Reception issue = issue(connecteur, message);
        uniteDeTravail.executer(() -> journal.consigner(connecteur, issue, contenu));
        return new ReceptionVue(issue.statut().name(), issue.motif(), false);
    }

    private MessageEntrant.Reception issue(Connecteur connecteur, MessageHl7 message) {
        try {
            StatutMessage statut = uniteDeTravail.executer(() -> traitement.appliquer(connecteur, message));
            return journal.issue(message.controle(), message.evenement(), statut, Optional.empty());
        } catch (ExceptionMetier refus) {
            return journal.issue(message.controle(), message.evenement(), StatutMessage.EXCEPTION, Optional.of(motif(refus)));
        }
    }

    /** Motif stable visible dans UI-23 : pour une validation, le code du premier champ refusé, plus parlant que le générique. */
    static String motif(ExceptionMetier refus) {
        if (refus instanceof ValidationEchouee validation) {
            return validation.erreurs().getFirst().code();
        }
        return refus.code();
    }
}
