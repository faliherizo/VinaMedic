package ca.vinaitsolution.vinamedic.decision.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.decision.api.dto.ChirurgieReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.ConformiteProphylaxieReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.ConformiteRegleReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.RegleAlerteReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.TypeChirurgieReponse;
import ca.vinaitsolution.vinamedic.decision.application.vue.ChirurgieVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.ConformiteProphylaxieVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.TypeChirurgieVue;

/** Vues de l'antibioprophylaxie (VM-11) → réponses de l'API. */
public final class ProphylaxieMappeur {

    private ProphylaxieMappeur() {
    }

    public static PageReponse<ChirurgieReponse> chirurgies(Page<ChirurgieVue> page) {
        return new PageReponse<>(page.elements().stream().map(ProphylaxieMappeur::chirurgie).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    public static ChirurgieReponse chirurgie(ChirurgieVue vue) {
        return new ChirurgieReponse(vue.id(), vue.patientId(), new TypeChirurgieReponse(vue.typeChirurgie(), vue.typeLibelles()),
                vue.incisionLe(), vue.finLe(), vue.source(), vue.saisiePar().orElse(null), vue.saisieLe(), vue.estAnnulee(),
                vue.annuleeLe().orElse(null), vue.motifAnnulation().orElse(null), vue.version());
    }

    public static TypeChirurgieReponse type(TypeChirurgieVue vue) {
        return new TypeChirurgieReponse(vue.code(), vue.libelles());
    }

    public static ConformiteProphylaxieReponse conformite(ConformiteProphylaxieVue vue) {
        return new ConformiteProphylaxieReponse(vue.du(), vue.au(), vue.chirurgies(), vue.regles().stream()
                .map(regle -> new ConformiteRegleReponse(new RegleAlerteReponse(regle.regleId(), regle.code(), regle.libelles()),
                        regle.strategie(), regle.jugees(), regle.conformes(), regle.nonConformes(), regle.sansObjet(),
                        regle.tauxConformite().orElse(null))).toList());
    }
}
