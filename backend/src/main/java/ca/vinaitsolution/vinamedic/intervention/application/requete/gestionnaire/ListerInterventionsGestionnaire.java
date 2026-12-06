package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerInterventionsRequete;
import ca.vinaitsolution.vinamedic.intervention.application.service.Habillage;
import ca.vinaitsolution.vinamedic.intervention.application.service.LieuxDesUsagers;
import ca.vinaitsolution.vinamedic.intervention.application.service.UsagersDesUnites;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionLocaliseeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.LieuUsagerVue;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Liste paginée des interventions, habillée (libellés courants, noms des auteurs) et localisée (lieu des usagers, VM-27). */
public class ListerInterventionsGestionnaire {

    private final InterventionLecture lecture;
    private final UsagersDesUnites unites;
    private final Habillage habillage;
    private final LieuxDesUsagers lieux;

    public ListerInterventionsGestionnaire(InterventionLecture lecture, UsagersDesUnites unites, Habillage habillage,
                                           LieuxDesUsagers lieux) {
        this.lecture = lecture;
        this.unites = unites;
        this.habillage = habillage;
        this.lieux = lieux;
    }

    /** Le filtre d'unité est résolu en usagers (unité courante, ADR 0065) avant la lecture ; le lieu de la page est lu en lot après. */
    public Page<InterventionLocaliseeVue> traiter(ListerInterventionsRequete requete) {
        CriteresInterventions demandes = requete.criteres();
        CriteresInterventions criteres = new CriteresInterventions(demandes.patient(), demandes.filtres(), demandes.estEnAttente(),
                unites.resoudre(requete.locataire(), demandes.filtres().unites()));
        Page<InterventionResumeVue> page = habillage.page(requete.locataire(), lecture.lister(requete.locataire(), criteres,
                requete.pagination()));
        Map<UUID, LieuUsagerVue> parUsager = lieux.de(requete.locataire(), page.elements().stream()
                .map(InterventionResumeVue::patientId).collect(Collectors.toSet()));
        return page.convertir(intervention -> new InterventionLocaliseeVue(intervention,
                Optional.ofNullable(parUsager.get(intervention.patientId()))));
    }
}
