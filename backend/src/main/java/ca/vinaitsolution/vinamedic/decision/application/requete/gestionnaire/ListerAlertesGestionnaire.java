package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresAlertes;
import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerAlertesRequete;
import ca.vinaitsolution.vinamedic.decision.application.service.LieuxDesUsagers;
import ca.vinaitsolution.vinamedic.decision.application.service.UsagersDesUnites;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteLocaliseeVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.LieuUsagerVue;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Liste des alertes (EF-11, EF-04, EF-17) : rang de priorité d'abord, « nouvelle du jour » au jour de l'horloge ; le filtre d'unité est
 * résolu en usagers (unité courante, ADR 0065) avant la lecture ; le lieu des usagers de la page est lu ensuite, en lot (VM-27).
 */
public class ListerAlertesGestionnaire {

    private final AlerteLecture lecture;
    private final UsagersDesUnites unites;
    private final LieuxDesUsagers lieux;
    private final Horloge horloge;

    public ListerAlertesGestionnaire(AlerteLecture lecture, UsagersDesUnites unites, LieuxDesUsagers lieux, Horloge horloge) {
        this.lecture = lecture;
        this.unites = unites;
        this.lieux = lieux;
        this.horloge = horloge;
    }

    public Page<AlerteLocaliseeVue> traiter(ListerAlertesRequete requete) {
        Page<AlerteVue> page = lecture.lister(requete.locataire(), new CriteresAlertes(requete.filtres(), requete.nouvellesDuJour(),
                requete.patient(), unites.resoudre(requete.locataire(), requete.filtres().unites()), horloge.aujourdhui(),
                requete.pagination()));
        Map<UUID, LieuUsagerVue> parUsager = lieux.de(requete.locataire(), page.elements().stream().map(AlerteVue::patientId)
                .collect(Collectors.toSet()));
        return page.convertir(alerte -> new AlerteLocaliseeVue(alerte, Optional.ofNullable(parUsager.get(alerte.patientId()))));
    }
}
