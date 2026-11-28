package ca.vinaitsolution.vinamedic.pharmacie.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AntimicrobienReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.DddReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.ParametresPharmacieReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.PeriodeSurveillanceReponse;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ParametresPharmacieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeSurveillanceVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.List;

/** Vues → réponses HTTP du référentiel des antimicrobiens (VM-01). */
public final class PharmacieMappeur {

    private PharmacieMappeur() {
    }

    public static PageReponse<AntimicrobienReponse> antimicrobiens(Page<AntimicrobienVue> page) {
        return new PageReponse<>(page.elements().stream().map(PharmacieMappeur::antimicrobien).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }

    public static AntimicrobienReponse antimicrobien(AntimicrobienVue vue) {
        AntimicrobienVue.Etat etat = vue.etat();
        return new AntimicrobienReponse(vue.id(), vue.code(), vue.libelles(), vue.abreviation(), vue.codeAtc(), vue.classeAtc(),
                etat.estSousSurveillance(), etat.dddEnVigueur().stream().map(PharmacieMappeur::ddd).toList(),
                etat.historiqueDdd().stream().map(PharmacieMappeur::ddd).toList(),
                etat.surveillances().stream().map(PharmacieMappeur::periode).toList(), vue.version());
    }

    public static ParametresPharmacieReponse parametres(ParametresPharmacieVue vue) {
        return new ParametresPharmacieReponse(vue.catalogueVoiesId().orElse(null), vue.catalogueUnitesId().orElse(null),
                vue.catalogueMedicamentsId().orElse(null),
                vue.catalogues().stream().map(catalogue -> new ParametresPharmacieReponse.CatalogueDesignable(catalogue.id(),
                        catalogue.code(), catalogue.libelles())).toList(), valeurs(vue.choix().voies()), valeurs(vue.choix().unites()),
                vue.version());
    }

    private static List<ParametresPharmacieReponse.ValeurDesignee> valeurs(List<ValeurCatalogueVue> valeurs) {
        return valeurs.stream().map(valeur -> new ParametresPharmacieReponse.ValeurDesignee(valeur.code(), valeur.libelles())).toList();
    }

    private static DddReponse ddd(DddVue vue) {
        return new DddReponse(vue.voie(), vue.quantite(), vue.unite(), vue.effetDu());
    }

    private static PeriodeSurveillanceReponse periode(PeriodeSurveillanceVue vue) {
        return new PeriodeSurveillanceReponse(vue.debut(), vue.fin().orElse(null));
    }
}
