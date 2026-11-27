package ca.vinaitsolution.vinamedic.pharmacie.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AntimicrobienReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.DddReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.PeriodeSurveillanceReponse;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeSurveillanceVue;

/** Vues → réponses HTTP du référentiel des antimicrobiens (VM-01). */
public final class PharmacieMappeur {

    private PharmacieMappeur() {
    }

    public static PageReponse<AntimicrobienReponse> antimicrobiens(Page<AntimicrobienVue> page) {
        return new PageReponse<>(page.elements().stream().map(PharmacieMappeur::antimicrobien).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }

    public static AntimicrobienReponse antimicrobien(AntimicrobienVue vue) {
        return new AntimicrobienReponse(vue.id(), vue.code(), vue.libelles(), vue.abreviation(), vue.codeAtc(), vue.classeAtc(),
                vue.estSousSurveillance(), vue.dddEnVigueur().stream().map(PharmacieMappeur::ddd).toList(),
                vue.historiqueDdd().stream().map(PharmacieMappeur::ddd).toList(),
                vue.surveillances().stream().map(PharmacieMappeur::periode).toList());
    }

    private static DddReponse ddd(DddVue vue) {
        return new DddReponse(vue.voie(), vue.quantite(), vue.unite(), vue.effetDu());
    }

    private static PeriodeSurveillanceReponse periode(PeriodeSurveillanceVue vue) {
        return new PeriodeSurveillanceReponse(vue.debut(), vue.fin().orElse(null));
    }
}
