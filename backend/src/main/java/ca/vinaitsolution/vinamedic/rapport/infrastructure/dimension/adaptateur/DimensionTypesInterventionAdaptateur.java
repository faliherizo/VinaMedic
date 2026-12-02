package ca.vinaitsolution.vinamedic.rapport.infrastructure.dimension.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.rapport.application.port.ValeursDimension;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ValeurFiltreVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/** Types d'intervention en vigueur du catalogue désigné par l'organisme (intervention), par code (VM-15b). */
@Component
public class DimensionTypesInterventionAdaptateur implements ValeursDimension {

    private final CataloguesIntervention catalogues;

    public DimensionTypesInterventionAdaptateur(CataloguesIntervention catalogues) {
        this.catalogues = catalogues;
    }

    @Override
    public Set<String> dimensions() {
        return Set.of("types");
    }

    @Override
    public List<ValeurFiltreVue> valeurs(LocataireId locataire, String dimension) {
        return catalogues.types(locataire).stream().filter(type -> type.estEnVigueur())
                .map(type -> new ValeurFiltreVue(type.code(), type.libelles())).toList();
    }
}
