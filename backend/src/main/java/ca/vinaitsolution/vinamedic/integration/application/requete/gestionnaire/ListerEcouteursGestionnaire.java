package ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.integration.application.port.EtatEcouteurs;
import ca.vinaitsolution.vinamedic.integration.application.requete.ListerEcouteursRequete;
import ca.vinaitsolution.vinamedic.integration.application.vue.EcouteurVue;

import java.util.List;

/** Écouteurs MLLP du tenant (ST-15 règle 11), lecture seule ; leur nombre est borné par la configuration de l'installation. */
public class ListerEcouteursGestionnaire {

    private final EtatEcouteurs etat;

    public ListerEcouteursGestionnaire(EtatEcouteurs etat) {
        this.etat = etat;
    }

    @ReferentielBorne
    public List<EcouteurVue> traiter(ListerEcouteursRequete requete) {
        return etat.ecouteurs(requete.locataire());
    }
}
