package ca.vinaitsolution.vinamedic.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.locataire.application.port.PrefactureLecture;
import ca.vinaitsolution.vinamedic.locataire.application.requete.ListerPrefacturesRequete;
import ca.vinaitsolution.vinamedic.locataire.application.vue.PrefactureVue;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.Periode;

import java.util.List;

/** Préfactures d'une période, par code de tenant (MT-10 c). */
public class ListerPrefacturesGestionnaire {

    private final PrefactureLecture lecture;

    public ListerPrefacturesGestionnaire(PrefactureLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<PrefactureVue> traiter(ListerPrefacturesRequete requete) {
        return lecture.parPeriode(Periode.saisie(requete.periode()));
    }
}
