package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Critères d'un calcul de consommation en types neutres (port publié et API) : période, filtres à valeurs multiples (lieux en UUID
 * textuels, médecins prescripteurs par identifiant chez la source, VM-18) et axes de ventilation nommés. Des critères invalides lèvent la {@code ValidationEchouee} nommant le champ.
 */
public record CriteresConsommationVue(LocalDate du, LocalDate au, Set<String> installations, Set<String> unites,
                                      Set<String> molecules, Set<String> classesAtc, Set<String> voies, List<String> axes,
                                      Set<String> medecins) {

    public CriteresConsommationVue {
        installations = Set.copyOf(installations);
        unites = Set.copyOf(unites);
        molecules = Set.copyOf(molecules);
        classesAtc = Set.copyOf(classesAtc);
        voies = Set.copyOf(voies);
        axes = List.copyOf(axes);
        medecins = Set.copyOf(medecins);
    }
}
