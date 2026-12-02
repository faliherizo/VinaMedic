package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ParametresNotesVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;

/** Paramètres des notes du tenant (type d'identifiant imprimé comme NAM). */
public class LireParametresNotesGestionnaire {

    private final ParametresNotesRepository parametres;

    public LireParametresNotesGestionnaire(ParametresNotesRepository parametres) {
        this.parametres = parametres;
    }

    @ReferentielBorne
    public ParametresNotesVue traiter(LocataireId locataire) {
        return new ParametresNotesVue(parametres.lire(locataire).typeAssuranceMaladie());
    }
}
