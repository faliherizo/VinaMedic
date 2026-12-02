package ca.vinaitsolution.vinamedic.intervention.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.TypesDocuments;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/** Types de document (VM-13) : valeurs du catalogue désigné pour {@value TypesDocuments#ROLE}, par ordre puis code. */
@Component
public class TypesDocumentsAdaptateur implements TypesDocuments {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue catalogues;

    public TypesDocumentsAdaptateur(DesignationsCatalogues designations, ValeursCatalogue catalogues) {
        this.designations = designations;
        this.catalogues = catalogues;
    }

    @Override
    public boolean estDesigne(LocataireId locataire) {
        return designations.designe(locataire, ROLE).isPresent();
    }

    @Override
    public List<ValeurInterventionVue> valeurs(LocataireId locataire) {
        return designations.designe(locataire, ROLE).map(catalogue -> catalogues.valeurs(locataire, catalogue.toString()))
                .orElse(List.of()).stream()
                .sorted(Comparator.comparingInt(ValeurCatalogueVue::ordre).thenComparing(ValeurCatalogueVue::code))
                .map(valeur -> new ValeurInterventionVue(valeur.code(), valeur.libelles(), valeur.estEnVigueur())).toList();
    }
}
