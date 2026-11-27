package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Antimicrobien pour l'écran d'administration : état et DDD en vigueur à la date de référence de la lecture, historique complet
 * des DDD et des périodes de surveillance.
 */
public record AntimicrobienVue(UUID id, String code, Map<String, String> libelles, String abreviation, String codeAtc,
                               String classeAtc, boolean estSousSurveillance, List<DddVue> dddEnVigueur,
                               List<DddVue> historiqueDdd, List<PeriodeSurveillanceVue> surveillances) {

    public AntimicrobienVue {
        libelles = Map.copyOf(libelles);
        dddEnVigueur = List.copyOf(dddEnVigueur);
        historiqueDdd = List.copyOf(historiqueDdd);
        surveillances = List.copyOf(surveillances);
    }
}
