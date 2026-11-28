package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.decision.application.mappeur.ReglesMappeur;
import ca.vinaitsolution.vinamedic.decision.application.port.RegleLecture;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireRegleRequete;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;

import java.util.Optional;

/** Une règle et ses versions ; vide si elle n'existe pas ou appartient à un autre tenant (404 indistinct). */
public class LireRegleGestionnaire {

    private final RegleLecture lecture;
    private final AnnuaireAuteurs annuaire;
    private final Horloge horloge;

    public LireRegleGestionnaire(RegleLecture lecture, AnnuaireAuteurs annuaire, Horloge horloge) {
        this.lecture = lecture;
        this.annuaire = annuaire;
        this.horloge = horloge;
    }

    public Optional<RegleVue> traiter(LireRegleRequete requete) {
        return lecture.parId(requete.locataire(), requete.id())
                .map(regle -> ReglesMappeur.nommer(regle, requete.locataire(), annuaire, horloge.aujourdhui()));
    }
}
