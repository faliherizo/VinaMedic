package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.decision.application.mappeur.ReglesMappeur;
import ca.vinaitsolution.vinamedic.decision.application.port.RegleLecture;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerReglesRequete;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;

/** Règles du tenant et leurs versions (EF-19 : historique des seuils), auteurs nommés, version en vigueur signalée. */
public class ListerReglesGestionnaire {

    private final RegleLecture lecture;
    private final AnnuaireAuteurs annuaire;
    private final Horloge horloge;

    public ListerReglesGestionnaire(RegleLecture lecture, AnnuaireAuteurs annuaire, Horloge horloge) {
        this.lecture = lecture;
        this.annuaire = annuaire;
        this.horloge = horloge;
    }

    public Page<RegleVue> traiter(ListerReglesRequete requete) {
        return lecture.lister(requete.locataire(), requete.pagination())
                .convertir(regle -> ReglesMappeur.nommer(regle, requete.locataire(), annuaire, horloge.aujourdhui()));
    }
}
