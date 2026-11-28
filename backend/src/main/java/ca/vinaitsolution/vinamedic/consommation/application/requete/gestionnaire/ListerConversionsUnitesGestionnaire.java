package ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConversionUniteLecture;
import ca.vinaitsolution.vinamedic.consommation.application.requete.ListerConversionsUnitesRequete;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConversionUniteVue;

public class ListerConversionsUnitesGestionnaire {

    private final ConversionUniteLecture lecture;

    public ListerConversionsUnitesGestionnaire(ConversionUniteLecture lecture) {
        this.lecture = lecture;
    }

    public Page<ConversionUniteVue> traiter(ListerConversionsUnitesRequete requete) {
        return lecture.lister(requete.locataire(), requete.pagination());
    }
}
