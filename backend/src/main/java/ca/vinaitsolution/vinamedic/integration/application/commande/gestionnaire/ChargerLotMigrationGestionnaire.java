package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.integration.application.commande.ChargerLotMigrationCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.mappeur.LotMigrationMappeur;
import ca.vinaitsolution.vinamedic.integration.application.vue.LotMigrationVue;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.LotMigration;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.LotMigrationRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.service.DecoupageLotHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.BilanLot;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.IssueMessageLot;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.LotMigrationId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageLot;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;

import java.util.List;
import java.util.Optional;

/**
 * Rejoue un lot de migration dans la réception courante (ST-10, ADR 0023) : mêmes validations, correspondances et exceptions que le
 * flux, chaque message dans sa propre transaction ; un message déjà traité compte comme doublon. Le rapport est conservé.
 */
public class ChargerLotMigrationGestionnaire {

    private final ConnecteurRepository connecteurs;
    private final RecevoirMessageGestionnaire reception;
    private final LotMigrationRepository lots;
    private final Outils outils;

    public ChargerLotMigrationGestionnaire(ConnecteurRepository connecteurs, RecevoirMessageGestionnaire reception, LotMigrationRepository lots,
                                           Outils outils) {
        this.connecteurs = connecteurs;
        this.reception = reception;
        this.lots = lots;
        this.outils = outils;
    }

    public LotMigrationVue traiter(ChargerLotMigrationCommande commande) {
        List<MessageLot> messages = DecoupageLotHl7.decouper(commande.contenu());
        CodeConnecteur code = new CodeConnecteur(commande.codeConnecteur());
        connecteurs.parCode(commande.locataire(), code).orElseThrow(ConnecteurIntrouvable::new).exigerActif();
        BilanLot bilan = BilanLot.VIDE;
        for (MessageLot message : messages) {
            bilan = compter(bilan, commande, message);
        }
        LotMigration lot = new LotMigration(new LotMigrationId(outils.generateur().nouveau()), commande.locataire(),
                new LotMigration.Chargement(code, outils.horloge().maintenant()), bilan);
        lots.ajouter(lot);
        return LotMigrationMappeur.vue(lot);
    }

    private BilanLot compter(BilanLot bilan, ChargerLotMigrationCommande commande, MessageLot message) {
        try {
            ReceptionVue issue = reception.traiter(new RecevoirMessageCommande(commande.locataire(), commande.codeConnecteur(), message.contenu()));
            return bilan.compter(issue(issue), issue.motif(), message.controle());
        } catch (ExceptionMetier refus) {
            return bilan.compter(IssueMessageLot.REJETE, Optional.of(RecevoirMessageGestionnaire.motif(refus)), message.controle());
        }
    }

    private static IssueMessageLot issue(ReceptionVue reception) {
        if (reception.estDoublon()) {
            return IssueMessageLot.DOUBLON;
        }
        return switch (StatutMessage.valueOf(reception.statut())) {
            case TRAITE -> IssueMessageLot.TRAITE;
            case SANS_EFFET -> IssueMessageLot.SANS_EFFET;
            case RECU, EXCEPTION -> IssueMessageLot.REJETE;
        };
    }

    /** Horloge et identifiants injectés. */
    public record Outils(Horloge horloge, GenerateurIdentifiant generateur) {
    }
}
