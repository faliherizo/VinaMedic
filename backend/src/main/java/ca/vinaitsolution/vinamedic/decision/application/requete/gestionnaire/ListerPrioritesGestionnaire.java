package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.decision.application.port.EchellePriorites;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerPrioritesRequete;
import ca.vinaitsolution.vinamedic.decision.application.vue.PrioriteVue;

import java.util.List;

/** Échelle de priorité du tenant (bornée : un catalogue du référentiel), pour les filtres et le formulaire des règles. */
public class ListerPrioritesGestionnaire {

    private final EchellePriorites echelle;

    public ListerPrioritesGestionnaire(EchellePriorites echelle) {
        this.echelle = echelle;
    }

    @ReferentielBorne
    public List<PrioriteVue> traiter(ListerPrioritesRequete requete) {
        return echelle.priorites(requete.locataire());
    }
}
