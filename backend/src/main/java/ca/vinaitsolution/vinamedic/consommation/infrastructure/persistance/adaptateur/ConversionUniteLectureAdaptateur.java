package ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConversionUniteLecture;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConversionUniteVue;
import ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.depot.ConversionUniteDepot;
import ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.mappeur.ConversionPersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Liste paginée des conversions du tenant, triée par unité source puis cible. */
@Repository
public class ConversionUniteLectureAdaptateur implements ConversionUniteLecture {

    private final ConversionUniteDepot depot;
    private final PorteeLocataire portee;

    public ConversionUniteLectureAdaptateur(ConversionUniteDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConversionUniteVue> lister(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<ConversionUniteVue> page = depot.findByLocataireIdOrderByUniteSourceAscUniteCibleAsc(
                locataire.valeur(), PageRequest.of(pagination.page() - 1, pagination.taille()))
                .map(ConversionPersistanceMappeur::vue);
        return new Page<>(page.getContent(), pagination.page(), pagination.taille(), page.getTotalElements());
    }
}
