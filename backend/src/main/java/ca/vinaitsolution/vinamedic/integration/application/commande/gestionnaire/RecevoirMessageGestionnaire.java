package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ReceptionOccupee;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.RefusDuContenu;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.RejeuNonJournalise;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.service.AnalyseurHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;

import java.util.Optional;

/**
 * Réception d'un message ADT, ORU ou de pharmacie (ST-01, ST-01 bis, VM-04) : connecteur actif du tenant du jeton (jamais celui du
 * message), analyse, puis, dans une même unité de travail (séquence S1) : réservation de la trace MSH-10 — un doublon est acquitté
 * sans retraitement, même reçu en parallèle —, application (tout ou rien) et consignation de l'issue. Un refus métier annule
 * l'application ; la mise en exception (code stable visible dans UI-23, contenu en quarantaine chiffrée s'il est rejouable) suit
 * dans une seconde unité, qui ne remplace jamais une trace devenue définitive entre-temps. Une réception concurrente qui tient la
 * trace trop longtemps, ou un rejeu que le journal refuse, ne laisse aucune quarantaine : le refus est rendu tel quel (VM-04b).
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
        return appliquer(connecteur, AnalyseurHl7.analyser(commande.contenu()), commande.contenu(), Optional.empty());
    }

    /**
     * Applique un message lisible (réception ou rejeu) et consigne son issue ; un rejeu est publié dans la transaction de son
     * issue, pour que le journal de configuration et l'effet soient validés ensemble (ADR 0013).
     */
    public ReceptionVue appliquer(Connecteur connecteur, MessageHl7 message, String contenu, Optional<Acteur> rejouePar) {
        try {
            return uniteDeTravail.executer(() -> {
                MessageEntrant trace = journal.reserver(connecteur, message);
                if (trace.estDefinitif()) {
                    return doublon(trace);
                }
                StatutMessage statut = traitement.appliquer(connecteur, message);
                journal.consigner(trace, journal.issue(message, statut, Optional.empty()), Optional.empty(), rejouePar);
                return new ReceptionVue(statut.name(), Optional.empty(), false);
            });
        } catch (ReceptionOccupee | RejeuNonJournalise refusSansQuarantaine) {
            throw refusSansQuarantaine;
        } catch (ExceptionMetier refus) {
            Optional<String> aConserver = refus instanceof RefusDuContenu ? Optional.empty() : Optional.of(contenu);
            return uniteDeTravail.executer(() -> mettreEnException(connecteur, message, motif(refus),
                    new Contenu(aConserver, rejouePar)));
        }
    }

    /**
     * Contenu à conserver pour un rejeu depuis l'écran (absent pour un refus que seule la source peut corriger, VM-04b) et acteur
     * d'un rejeu, consignés avec l'exception.
     */
    private record Contenu(Optional<String> aConserver, Optional<Acteur> rejouePar) {
    }

    private ReceptionVue mettreEnException(Connecteur connecteur, MessageHl7 message, String motif, Contenu contenu) {
        MessageEntrant trace = journal.reserver(connecteur, message);
        if (trace.estDefinitif()) {
            return doublon(trace);
        }
        journal.consigner(trace, journal.issue(message, StatutMessage.EXCEPTION, Optional.of(motif)), contenu.aConserver(),
                contenu.rejouePar());
        return new ReceptionVue(StatutMessage.EXCEPTION.name(), Optional.of(motif), false);
    }

    private static ReceptionVue doublon(MessageEntrant trace) {
        return new ReceptionVue(trace.reception().statut().name(), trace.reception().motif(), true);
    }

    /** Motif stable visible dans UI-23 : pour une validation, le code du premier champ refusé, plus parlant que le générique. */
    static String motif(ExceptionMetier refus) {
        if (refus instanceof ValidationEchouee validation) {
            return validation.erreurs().getFirst().code();
        }
        return refus.code();
    }
}
