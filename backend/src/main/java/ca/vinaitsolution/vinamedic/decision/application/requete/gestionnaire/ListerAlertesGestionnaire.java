package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresAlertes;
import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerAlertesRequete;
import ca.vinaitsolution.vinamedic.decision.application.service.UsagersDesUnites;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;

/**
 * Liste des alertes (EF-11, EF-04) : rang de priorité d'abord, « nouvelle du jour » au jour de l'horloge ; le filtre d'unité est
 * résolu en usagers (unité courante, ADR 0065) avant la lecture.
 */
public class ListerAlertesGestionnaire {

    private final AlerteLecture lecture;
    private final UsagersDesUnites unites;
    private final Horloge horloge;

    public ListerAlertesGestionnaire(AlerteLecture lecture, UsagersDesUnites unites, Horloge horloge) {
        this.lecture = lecture;
        this.unites = unites;
        this.horloge = horloge;
    }

    public Page<AlerteVue> traiter(ListerAlertesRequete requete) {
        return lecture.lister(requete.locataire(), new CriteresAlertes(requete.filtres(), requete.nouvellesDuJour(), requete.patient(),
                unites.resoudre(requete.locataire(), requete.filtres().unites()), horloge.aujourdhui(), requete.pagination()));
    }
}
