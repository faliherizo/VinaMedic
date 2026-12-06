package ca.vinaitsolution.vinamedic.intervention.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.intervention.api.dto.CataloguesInterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.EntreeInterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.InterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.InterventionResumeReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.LieuInterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.ValeurInterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CataloguesInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.EntreeInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionLocaliseeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.LieuUsagerVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;

/** Vues de l'application → réponses HTTP (structure seulement ; une valeur ou un nom absent devient {@code null}). */
public final class InterventionMappeur {

    private InterventionMappeur() {
    }

    /** Interventions de la page, chacune avec le lieu de son usager s'il est connu et dans la portée (VM-27). */
    public static PageReponse<InterventionResumeReponse> interventions(Page<InterventionLocaliseeVue> page) {
        return new PageReponse<>(page.elements().stream().map(localisee -> resume(localisee.intervention(),
                localisee.lieu().map(InterventionMappeur::lieu).orElse(null))).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    private static InterventionResumeReponse resume(InterventionResumeVue vue, LieuInterventionReponse lieu) {
        InterventionResumeVue.Etat etat = vue.etat();
        return new InterventionResumeReponse(vue.id(), vue.patientId(), vue.alerteId().orElse(null), vue.du(), valeur(etat.type()),
                etat.resultat().map(InterventionMappeur::valeur).orElse(null), etat.recommandation(), vue.consignation().le(),
                vue.consignation().par().nomAffiche().orElse(null), vue.dernierSuiviDu().orElse(null), vue.entrees(), vue.version(),
                lieu);
    }

    private static LieuInterventionReponse lieu(LieuUsagerVue lieu) {
        return new LieuInterventionReponse(lieu.installationId(), lieu.installationCode(),
                lieu.unite().map(LieuUsagerVue.Unite::id).orElse(null), lieu.unite().map(LieuUsagerVue.Unite::nom).orElse(null));
    }

    /** Détail d'une intervention et de son historique ; sans lieu (la liste le porte, VM-27). */
    public static InterventionReponse intervention(InterventionVue vue) {
        InterventionResumeReponse resume = resume(vue.resume(), null);
        return new InterventionReponse(resume.id(), resume.patientId(), resume.alerteId(), resume.du(), resume.type(),
                resume.resultat(), resume.recommandation(), resume.consigneeLe(), resume.consigneePar(), resume.dernierSuiviDu(),
                resume.entrees(), resume.version(), vue.historique().stream().map(InterventionMappeur::entree).toList());
    }

    public static CataloguesInterventionReponse catalogues(CataloguesInterventionVue vue) {
        return new CataloguesInterventionReponse(vue.types().stream().map(InterventionMappeur::valeur).toList(),
                vue.resultats().stream().map(InterventionMappeur::valeur).toList());
    }

    private static EntreeInterventionReponse entree(EntreeInterventionVue vue) {
        return new EntreeInterventionReponse(vue.rang(), vue.nature(), vue.datee(), vue.le(), vue.par().nomAffiche().orElse(null),
                vue.type().map(InterventionMappeur::valeur).orElse(null), vue.resultat().map(InterventionMappeur::valeur).orElse(null),
                vue.texte().orElse(null), vue.motif().orElse(null));
    }

    public static ValeurInterventionReponse valeur(ValeurInterventionVue vue) {
        return new ValeurInterventionReponse(vue.code(), vue.libelles(), vue.estEnVigueur());
    }
}
