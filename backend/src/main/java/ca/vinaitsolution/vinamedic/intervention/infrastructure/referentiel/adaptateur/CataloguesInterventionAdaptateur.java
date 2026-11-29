package ca.vinaitsolution.vinamedic.intervention.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Types et résultats lus au référentiel (ports publiés) : valeurs du catalogue désigné pour le rôle, par ordre puis code ; une
 * valeur retirée ou suspendue reste listée (non en vigueur) pour nommer les interventions passées.
 */
@Component
public class CataloguesInterventionAdaptateur implements CataloguesIntervention {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue catalogues;

    public CataloguesInterventionAdaptateur(DesignationsCatalogues designations, ValeursCatalogue catalogues) {
        this.designations = designations;
        this.catalogues = catalogues;
    }

    @Override
    public boolean sontDesignes(LocataireId locataire) {
        return designations.designe(locataire, TYPES).isPresent() && designations.designe(locataire, RESULTATS).isPresent();
    }

    @Override
    public List<ValeurInterventionVue> types(LocataireId locataire) {
        return valeurs(locataire, TYPES);
    }

    @Override
    public List<ValeurInterventionVue> resultats(LocataireId locataire) {
        return valeurs(locataire, RESULTATS);
    }

    private List<ValeurInterventionVue> valeurs(LocataireId locataire, String role) {
        return designations.designe(locataire, role).map(catalogue -> catalogues.valeurs(locataire, catalogue.toString()))
                .orElse(List.of()).stream()
                .sorted(Comparator.comparingInt(ValeurCatalogueVue::ordre).thenComparing(ValeurCatalogueVue::code))
                .map(valeur -> new ValeurInterventionVue(valeur.code(), valeur.libelles(), valeur.estEnVigueur())).toList();
    }
}
