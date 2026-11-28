package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.decision.application.vue.StrategieVue;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;

import java.util.List;

/** Stratégies livrées et leurs paramètres déclarés (bornées : le code les fixe), pour construire le formulaire d'une version. */
public class ListerStrategiesGestionnaire {

    private final PolitiquesDepistage politiques;

    public ListerStrategiesGestionnaire(PolitiquesDepistage politiques) {
        this.politiques = politiques;
    }

    @ReferentielBorne
    public List<StrategieVue> traiter() {
        return politiques.toutes().stream().map(politique -> new StrategieVue(politique.type().name(),
                politique.type().nature().name(), politiques.parametres(politique.type()).stream()
                        .map(definition -> new StrategieVue.ParametreVue(definition.nom(), definition.type().name(),
                                definition.estObligatoire(), definition.minimum(), definition.maximum())).toList()))
                .toList();
    }
}
