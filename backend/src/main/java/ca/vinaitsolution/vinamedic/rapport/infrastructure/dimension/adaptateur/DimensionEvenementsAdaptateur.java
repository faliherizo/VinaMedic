package ca.vinaitsolution.vinamedic.rapport.infrastructure.dimension.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.EvenementsLaboratoire;
import ca.vinaitsolution.vinamedic.rapport.application.port.ValeursDimension;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ValeurFiltreVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Événements des corrélations (VM-16b, ADR 0059) : organismes en culture (ex. <i>C. difficile</i>, catalogue des organismes du
 * laboratoire), puis analyses d'événement sans culture (ex. toxine, catalogue désigné pour
 * {@value EvenementsLaboratoire#ROLE_ANALYSES_EVENEMENT}), en vigueur. Sans désignation : aucune valeur de cette source.
 */
@Component
public class DimensionEvenementsAdaptateur implements ValeursDimension {

    private final DimensionOrganismesAdaptateur organismes;
    private final DesignationsCatalogues designations;
    private final ValeursCatalogue catalogues;

    public DimensionEvenementsAdaptateur(DimensionOrganismesAdaptateur organismes, DesignationsCatalogues designations,
                                         ValeursCatalogue catalogues) {
        this.organismes = organismes;
        this.designations = designations;
        this.catalogues = catalogues;
    }

    @Override
    public Set<String> dimensions() {
        return Set.of("evenements");
    }

    @Override
    public List<ValeurFiltreVue> valeurs(LocataireId locataire, String dimension) {
        List<ValeurFiltreVue> analyses = designations.designe(locataire, EvenementsLaboratoire.ROLE_ANALYSES_EVENEMENT)
                .map(catalogue -> catalogues.valeurs(locataire, catalogue.toString()).stream().filter(valeur -> valeur.estEnVigueur())
                        .map(valeur -> new ValeurFiltreVue(valeur.id().toString(), valeur.libelles())).toList())
                .orElse(List.of());
        return Stream.concat(organismes.valeurs(locataire, "organismes").stream(), analyses.stream()).toList();
    }
}
