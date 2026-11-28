package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import ca.vinaitsolution.vinamedic.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Désignations du tenant, catalogues parmi lesquels choisir, valeurs proposées (en vigueur, non suspendues) des catalogues
 * désignés — les sélecteurs de voie et d'unité de l'écran (référentiels bornés) — et version courante (ETag, ADR 0040).
 */
public record ParametresPharmacieVue(Optional<UUID> catalogueVoiesId, Optional<UUID> catalogueUnitesId,
                                     Optional<UUID> catalogueMedicamentsId,
                                     List<CatalogueVue> catalogues, Choix choix, long version) {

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
