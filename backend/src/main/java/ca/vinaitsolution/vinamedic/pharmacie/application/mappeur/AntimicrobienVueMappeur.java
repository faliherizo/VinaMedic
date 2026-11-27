package ca.vinaitsolution.vinamedic.pharmacie.application.mappeur;

import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeSurveillanceVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;

import java.time.LocalDate;

/** Agrégat → vues : l'état « à une date » est calculé par le domaine, jamais recalculé ici. */
public final class AntimicrobienVueMappeur {

    private AntimicrobienVueMappeur() {
    }

    public static AntimicrobienVue vue(Antimicrobien antimicrobien, LocalDate reference) {
        Antimicrobien.Description description = antimicrobien.description();
        return new AntimicrobienVue(antimicrobien.id().valeur(), antimicrobien.identite().code().valeur(),
                description.libelles().parLangue(), description.abreviation().valeur(), description.codeAtc().valeur(),
                description.codeAtc().classe(), antimicrobien.estSousSurveillanceLe(reference),
                antimicrobien.dddEnVigueurLe(reference).stream().map(AntimicrobienVueMappeur::ddd).toList(),
                antimicrobien.ddd().stream().map(AntimicrobienVueMappeur::ddd).toList(),
                antimicrobien.surveillances().stream().map(AntimicrobienVueMappeur::periode).toList());
    }

    public static AntimicrobienPublieVue publie(Antimicrobien antimicrobien) {
        Antimicrobien.Description description = antimicrobien.description();
        return new AntimicrobienPublieVue(antimicrobien.id().valeur(), antimicrobien.identite().code().valeur(),
                description.libelles().parLangue(), description.abreviation().valeur(), description.codeAtc().valeur(),
                description.codeAtc().classe());
    }

    public static DddVue ddd(DddReference reference) {
        return new DddVue(reference.voie().code(), reference.quantite().valeur(), reference.unite().code(), reference.effetDu());
    }

    private static PeriodeSurveillanceVue periode(PeriodeSurveillance periode) {
        return new PeriodeSurveillanceVue(periode.debut(), periode.fin());
    }
}
