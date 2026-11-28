package ca.vinaitsolution.vinamedic.pharmacie.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AdministrationPatientReponse;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationVue;

/** Vues → réponses HTTP des administrations (VM-04) ; une valeur absente devient {@code null} dans le JSON. */
public final class AdministrationMappeur {

    private AdministrationMappeur() {
    }

    public static PageReponse<AdministrationPatientReponse> administrations(Page<AdministrationVue> page) {
        return new PageReponse<>(page.elements().stream().map(AdministrationMappeur::administration).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }

    static AdministrationPatientReponse administration(AdministrationVue vue) {
        AdministrationVue.Molecule molecule = vue.molecule();
        return new AdministrationPatientReponse(vue.id(), molecule.id(), molecule.code(), molecule.abreviation(),
                molecule.libelles(), vue.quantite(), vue.unite(), vue.voie(), vue.administreeLe(), vue.jour(),
                vue.frequence().orElse(null), vue.ordonnanceSource().orElse(null), vue.identifiantSource(),
                vue.sejourId().orElse(null), vue.etat(), vue.recueLe());
    }
}
