package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinamedic.integration.application.vue.MessageVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.DefinitionConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.NomConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ParametresConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.ConnecteurJpa;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.MessageEntrantJpa;

import java.util.Optional;

/** Entités JPA ⇄ agrégats et vues de l'intégration. */
public final class IntegrationPersistanceMappeur {

    private IntegrationPersistanceMappeur() {
    }

    public static Connecteur connecteur(ConnecteurJpa ligne) {
        return new Connecteur(new ConnecteurId(ligne.id()), new LocataireId(ligne.locataireId()), new Connecteur.Etat(
                new DefinitionConnecteur(new CodeConnecteur(ligne.code()), new NomConnecteur(ligne.nom())),
                new ParametresConnecteur(ligne.systemeSource(), ligne.installationId(), ligne.typeDossier(),
                        Optional.ofNullable(ligne.typeProvincial())), ligne.estActif()));
    }

    public static ConnecteurVue connecteurVue(ConnecteurJpa ligne) {
        return new ConnecteurVue(ligne.id(), ligne.code(), ligne.nom(), ligne.systemeSource(), ligne.installationId(),
                ligne.typeDossier(), Optional.ofNullable(ligne.typeProvincial()), ligne.estActif());
    }

    public static MessageEntrant message(MessageEntrantJpa ligne) {
        return new MessageEntrant(new MessageId(ligne.id()), new LocataireId(ligne.locataireId()),
                new ConnecteurId(ligne.connecteurId()), new MessageEntrant.Reception(ligne.controle(), ligne.evenement(),
                StatutMessage.valueOf(ligne.statut()), Optional.ofNullable(ligne.motif()), ligne.recuLe()));
    }

    public static MessageVue messageVue(MessageEntrantJpa ligne, boolean estRejouable) {
        return new MessageVue(ligne.id(), ligne.connecteurId(), ligne.controle(), ligne.evenement(), ligne.statut(),
                Optional.ofNullable(ligne.motif()), ligne.recuLe(), estRejouable);
    }
}
