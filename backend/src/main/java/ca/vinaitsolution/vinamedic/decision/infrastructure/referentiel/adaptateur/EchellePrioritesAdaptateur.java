package ca.vinaitsolution.vinamedic.decision.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.EchellePriorites;
import ca.vinaitsolution.vinamedic.decision.application.vue.PrioriteVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Échelle de priorité lue au référentiel (ports publiés) : valeurs en vigueur du catalogue désigné pour {@value #ROLE}, par ordre
 * puis code ; le rang est la position dans l'échelle (1 = la première), quel que soit l'ordre saisi.
 */
@Component
public class EchellePrioritesAdaptateur implements EchellePriorites {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue catalogues;

    public EchellePrioritesAdaptateur(DesignationsCatalogues designations, ValeursCatalogue catalogues) {
        this.designations = designations;
        this.catalogues = catalogues;
    }

    @Override
    public boolean estDesignee(LocataireId locataire) {
        return designations.designe(locataire, ROLE).isPresent();
    }

    @Override
    public List<PrioriteVue> priorites(LocataireId locataire) {
        List<ValeurCatalogueVue> valeurs = designations.designe(locataire, ROLE)
                .map(catalogue -> catalogues.valeurs(locataire, catalogue.toString())).orElse(List.of()).stream()
                .filter(ValeurCatalogueVue::estEnVigueur)
                .sorted(Comparator.comparingInt(ValeurCatalogueVue::ordre).thenComparing(ValeurCatalogueVue::code)).toList();
        return IntStream.range(0, valeurs.size())
                .mapToObj(rang -> new PrioriteVue(valeurs.get(rang).code(), rang + 1, valeurs.get(rang).libelles())).toList();
    }
}
