package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import ca.vinaitsolution.vinamedic.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Désignations du tenant, catalogues parmi lesquels choisir, et valeurs proposées (en vigueur, non suspendues) des catalogues
 * désignés : les sélecteurs de voie et d'unité de l'écran (référentiels bornés).
 */
public record ParametresPharmacieVue(Optional<UUID> catalogueVoiesId, Optional<UUID> catalogueUnitesId,
                                     List<CatalogueVue> catalogues, Choix choix) {

    /** Valeurs proposées des catalogues désignés ; vides tant que rien n'est désigné. */
    public record Choix(List<ValeurCatalogueVue> voies, List<ValeurCatalogueVue> unites) {

        public Choix {
            voies = List.copyOf(voies);
            unites = List.copyOf(unites);
        }
    }

    public ParametresPharmacieVue {
        catalogues = List.copyOf(catalogues);
    }
}
