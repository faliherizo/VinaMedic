package ca.vinaitsolution.vinamedic.integration.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.integration.api.dto.ConnecteurReponse;
import ca.vinaitsolution.vinamedic.integration.api.dto.EcouteurReponse;
import ca.vinaitsolution.vinamedic.integration.api.dto.LotMigrationReponse;
import ca.vinaitsolution.vinamedic.integration.api.dto.MessageReponse;
import ca.vinaitsolution.vinamedic.integration.api.dto.NouveauConnecteurDemande;
import ca.vinaitsolution.vinamedic.integration.api.dto.ReceptionReponse;
import ca.vinaitsolution.vinamedic.integration.application.commande.CreerConnecteurCommande;
import ca.vinaitsolution.vinamedic.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinamedic.integration.application.vue.EcouteurVue;
import ca.vinaitsolution.vinamedic.integration.application.vue.LotMigrationVue;
import ca.vinaitsolution.vinamedic.integration.application.vue.MessageVue;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;

import java.util.Optional;

public final class IntegrationMappeur {

    private IntegrationMappeur() {
    }

    public static CreerConnecteurCommande.Configuration configuration(NouveauConnecteurDemande demande) {
        return new CreerConnecteurCommande.Configuration(demande.systemeSource(), Optional.ofNullable(demande.installationId()),
                demande.typeDossier(), Optional.ofNullable(demande.typeProvincial()).filter(type -> !type.isBlank()));
    }

    public static ConnecteurReponse connecteur(ConnecteurVue vue) {
        return new ConnecteurReponse(vue.id(), vue.code(), vue.nom(), vue.systemeSource(), vue.installationId(),
                vue.typeDossier(), vue.typeProvincial().orElse(null), vue.estActif());
    }

    public static PageReponse<MessageReponse> exceptions(Page<MessageVue> page) {
        return new PageReponse<>(page.elements().stream().map(vue -> new MessageReponse(vue.id(), vue.connecteurId(),
                vue.controle(), vue.evenement(), vue.statut(), vue.motif().orElse(null), vue.recuLe(),
                vue.estRejouable())).toList(),
                page.page(), page.taille(), page.total(), page.totalPages());
    }

    public static LotMigrationReponse lot(LotMigrationVue vue) {
        LotMigrationVue.Volumes volumes = vue.volumes();
        return new LotMigrationReponse(vue.id(), vue.connecteur(), vue.chargeLe(), volumes.lus(), volumes.traites(), volumes.sansEffet(),
                volumes.doublons(), volumes.rejetes(), vue.tauxRejet(), vue.causes().stream().map(cause -> new LotMigrationReponse.Cause(
                cause.code(), cause.nombre(), cause.echantillons())).toList());
    }

    public static PageReponse<LotMigrationReponse> lots(Page<LotMigrationVue> page) {
        return new PageReponse<>(page.elements().stream().map(IntegrationMappeur::lot).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    public static ReceptionReponse reception(ReceptionVue vue) {
        return new ReceptionReponse(vue.statut(), vue.motif().orElse(null), vue.estDoublon());
    }

    public static EcouteurReponse ecouteur(EcouteurVue vue) {
        return new EcouteurReponse(vue.connecteur(), vue.port(), vue.estChiffre(), vue.estMutuel(), vue.estALEcoute(), vue.connexionsActives(),
                vue.dernierMessage().orElse(null));
    }
}
