package ca.vinaitsolution.vinamedic.rapport.infrastructure.dimension.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.rapport.application.port.ValeursDimension;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ValeurFiltreVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Organismes du catalogue désigné par le laboratoire, en vigueur (VM-15b) : organismes de la résistance et organismes « événements »
 * des corrélations (ex. *C. difficile*, valeur du catalogue du tenant). Sans catalogue désigné : aucune valeur.
 */
@Component
public class DimensionOrganismesAdaptateur implements ValeursDimension {

    private final CataloguesLaboratoire laboratoire;
    private final ValeursCatalogue catalogues;

    public DimensionOrganismesAdaptateur(CataloguesLaboratoire laboratoire, ValeursCatalogue catalogues) {
        this.laboratoire = laboratoire;
        this.catalogues = catalogues;
    }

    @Override
    public Set<String> dimensions() {
        return Set.of("organismes", "evenements");
    }

    @Override
    public List<ValeurFiltreVue> valeurs(LocataireId locataire, String dimension) {
        return laboratoire.catalogueOrganismes(locataire).map(catalogue -> catalogues.valeurs(locataire, catalogue).stream()
                .filter(valeur -> valeur.estEnVigueur()).map(valeur -> new ValeurFiltreVue(valeur.id().toString(), valeur.libelles()))
                .toList()).orElse(List.of());
    }
}
