package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerInterventionsRequete;
import ca.vinaitsolution.vinamedic.intervention.application.service.Habillage;
import ca.vinaitsolution.vinamedic.intervention.application.service.UsagersDesUnites;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;

/** Liste paginée des interventions, habillée (libellés courants, noms des auteurs). */
public class ListerInterventionsGestionnaire {

    private final InterventionLecture lecture;
    private final UsagersDesUnites unites;
    private final Habillage habillage;

    public ListerInterventionsGestionnaire(InterventionLecture lecture, UsagersDesUnites unites, Habillage habillage) {
        this.lecture = lecture;
        this.unites = unites;
        this.habillage = habillage;
    }

    /** Le filtre d'unité est résolu en usagers (unité courante, ADR 0065) avant la lecture. */
    public Page<InterventionResumeVue> traiter(ListerInterventionsRequete requete) {
        CriteresInterventions demandes = requete.criteres();
        CriteresInterventions criteres = new CriteresInterventions(demandes.patient(), demandes.filtres(), demandes.estEnAttente(),
                unites.resoudre(requete.locataire(), demandes.filtres().unites()));
        return habillage.page(requete.locataire(), lecture.lister(requete.locataire(), criteres, requete.pagination()));
    }
}
