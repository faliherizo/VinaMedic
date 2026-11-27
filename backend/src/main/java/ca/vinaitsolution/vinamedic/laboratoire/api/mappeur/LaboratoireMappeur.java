package ca.vinaitsolution.vinamedic.laboratoire.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.laboratoire.api.dto.CatalogueLaboratoireReponse;
import ca.vinaitsolution.vinamedic.laboratoire.api.dto.ParametresLaboratoireReponse;
import ca.vinaitsolution.vinamedic.laboratoire.api.dto.ResultatReponse;
import ca.vinaitsolution.vinamedic.laboratoire.api.dto.VersionResultatReponse;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ParametresLaboratoireVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatVue;

public final class LaboratoireMappeur {

    private LaboratoireMappeur() {
    }

    public static ParametresLaboratoireReponse parametres(ParametresLaboratoireVue vue) {
        return new ParametresLaboratoireReponse(vue.catalogueSpecimensId().orElse(null),
                vue.catalogueOrganismesId().orElse(null), vue.codesObservationOrganisme(), vue.catalogues().stream()
                .map(catalogue -> new CatalogueLaboratoireReponse(catalogue.id(), catalogue.code(), catalogue.libelles()))
                .toList());
    }

    public static PageReponse<ResultatReponse> resultats(Page<ResultatVue> page) {
        return new PageReponse<>(page.elements().stream().map(LaboratoireMappeur::resultat).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }

    private static ResultatReponse resultat(ResultatVue vue) {
        return new ResultatReponse(vue.id(), vue.systemeSource(), vue.identifiantSource(), vue.versions().stream()
                .map(version -> new VersionResultatReponse(version.numero(), version.statut(),
                        version.sejourId().orElse(null), version.typeSpecimenId(), version.organismeIds(),
                        version.preleveLe(), version.recuLe())).toList());
    }
}
