package ca.vinaitsolution.vinamedic.decision.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.TypesChirurgie;
import ca.vinaitsolution.vinamedic.decision.application.vue.TypeChirurgieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/** Types de chirurgie lus au référentiel (ports publiés) : valeurs en vigueur du catalogue désigné pour {@value #ROLE}. */
@Component
public class TypesChirurgieAdaptateur implements TypesChirurgie {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue catalogues;

    public TypesChirurgieAdaptateur(DesignationsCatalogues designations, ValeursCatalogue catalogues) {
        this.designations = designations;
        this.catalogues = catalogues;
    }

    @Override
    public List<TypeChirurgieVue> types(LocataireId locataire) {
        return designations.designe(locataire, ROLE).map(catalogue -> catalogues.valeurs(locataire, catalogue.toString()))
                .orElse(List.of()).stream().filter(ValeurCatalogueVue::estEnVigueur)
                .sorted(Comparator.comparingInt(ValeurCatalogueVue::ordre).thenComparing(ValeurCatalogueVue::code))
                .map(valeur -> new TypeChirurgieVue(valeur.code(), valeur.libelles())).toList();
    }
}
