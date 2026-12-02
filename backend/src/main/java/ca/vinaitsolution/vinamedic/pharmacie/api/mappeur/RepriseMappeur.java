package ca.vinaitsolution.vinamedic.pharmacie.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.DddReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.RepriseReponse;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.RepriseVue;

/** Journal des reprises lu → réponse HTTP (VM-01-R). */
public final class RepriseMappeur {

    private RepriseMappeur() {
    }

    public static PageReponse<RepriseReponse> reprises(Page<RepriseVue> page) {
        return new PageReponse<>(page.elements().stream().map(RepriseMappeur::reprise).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    private static RepriseReponse reprise(RepriseVue vue) {
        RepriseVue.Changement changement = vue.changement();
        return new RepriseReponse(vue.nature(), vue.voie().orElse(null), vue.date(),
                changement.avant().map(RepriseMappeur::ddd).orElse(null), changement.apres().map(RepriseMappeur::ddd).orElse(null),
                changement.finAvant().orElse(null), vue.trace().motif(), vue.trace().auteur().orElse(null), vue.trace().le());
    }

    private static DddReponse ddd(DddVue vue) {
        return new DddReponse(vue.voie(), vue.quantite(), vue.unite(), vue.effetDu());
    }
}
