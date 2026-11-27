package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.integration.application.port.IntegrationLecture;
import ca.vinaitsolution.vinamedic.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinamedic.integration.application.vue.MessageVue;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot.ConnecteurDepot;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot.MessageEntrantDepot;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.mappeur.IntegrationPersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class IntegrationLectureAdaptateur implements IntegrationLecture {

    private final ConnecteurDepot connecteurs;
    private final MessageEntrantDepot messages;
    private final PorteeLocataire portee;

    public IntegrationLectureAdaptateur(ConnecteurDepot connecteurs, MessageEntrantDepot messages, PorteeLocataire portee) {
        this.connecteurs = connecteurs;
        this.messages = messages;
        this.portee = portee;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<ConnecteurVue> connecteurs(LocataireId locataire) {
        portee.appliquer(locataire);
        return connecteurs.findFirst200ByLocataireIdOrderByCode(locataire.valeur()).stream()
                .map(IntegrationPersistanceMappeur::connecteurVue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MessageVue> exceptions(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<MessageVue> page = messages.findByLocataireIdAndStatutOrderByRecuLeDesc(
                locataire.valeur(), StatutMessage.EXCEPTION.name(), PageRequest.of(pagination.page() - 1,
                        pagination.taille())).map(IntegrationPersistanceMappeur::messageVue);
        return new Page<>(page.getContent(), pagination.page(), pagination.taille(), page.getTotalElements());
    }
}
