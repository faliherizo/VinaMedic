package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.List;
import java.util.UUID;

/**
 * Paramètres de l'antibiogramme cumulé en vigueur (seuil, spécimens de dépistage, version pour l'ETag) et spécimens proposés
 * (catalogue des spécimens du laboratoire ; vide tant qu'il n'est pas désigné).
 */
public record ParametresCumulVue(int seuilMinimal, List<UUID> specimensDepistage, long version,
                                 List<ValeurCatalogueVue> specimens) {

    public ParametresCumulVue {
        specimensDepistage = List.copyOf(specimensDepistage);
        specimens = List.copyOf(specimens);
    }
}
