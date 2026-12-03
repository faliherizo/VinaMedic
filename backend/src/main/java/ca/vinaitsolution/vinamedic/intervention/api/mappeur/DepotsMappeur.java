package ca.vinaitsolution.vinamedic.intervention.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.intervention.api.dto.DepotReponse;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DepotVue;

/** Dépôts (VM-13c) : vue → réponse. */
public final class DepotsMappeur {

    private DepotsMappeur() {
    }

    public static DepotReponse depot(DepotVue vue) {
        return new DepotReponse(vue.id(), vue.note(), vue.version(), vue.remplacee().orElse(null), vue.strategie(), vue.etat().statut(),
                vue.etat().tentatives(), vue.etat().motif().orElse(null), vue.etat().cree(), vue.etat().traite().orElse(null));
    }

    public static PageReponse<DepotReponse> page(Page<DepotVue> page) {
        return new PageReponse<>(page.elements().stream().map(DepotsMappeur::depot).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }
}
