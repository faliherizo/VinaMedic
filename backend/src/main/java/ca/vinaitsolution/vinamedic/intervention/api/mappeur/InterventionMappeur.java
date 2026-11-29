package ca.vinaitsolution.vinamedic.intervention.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.intervention.api.dto.CataloguesInterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.EntreeInterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.InterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.InterventionResumeReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.ValeurInterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CataloguesInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.EntreeInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;

/** Vues de l'application → réponses HTTP (structure seulement ; une valeur ou un nom absent devient {@code null}). */
public final class InterventionMappeur {

    private InterventionMappeur() {
    }

    public static PageReponse<InterventionResumeReponse> interventions(Page<InterventionResumeVue> page) {
        return new PageReponse<>(page.elements().stream().map(InterventionMappeur::resume).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    public static InterventionResumeReponse resume(InterventionResumeVue vue) {
        InterventionResumeVue.Etat etat = vue.etat();
        return new InterventionResumeReponse(vue.id(), vue.patientId(), vue.alerteId().orElse(null), vue.du(), valeur(etat.type()),
                etat.resultat().map(InterventionMappeur::valeur).orElse(null), etat.recommandation(), vue.consignation().le(),
                nom(vue.consignation().par()), vue.dernierSuiviDu().orElse(null), vue.entrees(), vue.version());
    }

    public static InterventionReponse intervention(InterventionVue vue) {
        InterventionResumeReponse resume = resume(vue.resume());
        return new InterventionReponse(resume.id(), resume.patientId(), resume.alerteId(), resume.du(), resume.type(),
                resume.resultat(), resume.recommandation(), resume.consigneeLe(), resume.consigneePar(), resume.dernierSuiviDu(),
                resume.entrees(), resume.version(), vue.historique().stream().map(InterventionMappeur::entree).toList());
    }

    public static CataloguesInterventionReponse catalogues(CataloguesInterventionVue vue) {
        return new CataloguesInterventionReponse(vue.types().stream().map(InterventionMappeur::valeur).toList(),
                vue.resultats().stream().map(InterventionMappeur::valeur).toList());
    }

    private static EntreeInterventionReponse entree(EntreeInterventionVue vue) {
        return new EntreeInterventionReponse(vue.rang(), vue.nature(), vue.datee(), vue.le(), nom(vue.par()),
                vue.type().map(InterventionMappeur::valeur).orElse(null), vue.resultat().map(InterventionMappeur::valeur).orElse(null),
                vue.texte().orElse(null), vue.motif().orElse(null));
    }

    /** Nom affiché, ou {@code null} si aucun compte ne porte le sujet (le client écrit « une autre personne »). */
    private static String nom(String nomAffiche) {
        return nomAffiche.isEmpty() ? null : nomAffiche;
    }

    private static ValeurInterventionReponse valeur(ValeurInterventionVue vue) {
        return new ValeurInterventionReponse(vue.code(), vue.libelles(), vue.estEnVigueur());
    }
}
