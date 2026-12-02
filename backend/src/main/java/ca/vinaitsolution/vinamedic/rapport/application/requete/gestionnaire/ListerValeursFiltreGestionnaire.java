package ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.rapport.application.port.ValeursDimension;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ListerValeursFiltreRequete;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ValeurFiltreVue;

import java.util.List;

/**
 * Valeurs proposées à un filtre de rapport (VM-15b) : la personne choisit dans une liste au lieu de saisir des codes ou des
 * identifiants. Un filtre qu'aucune stratégie ne sert est refusé sur {@code filtre} (400 {@value #FILTRE_INCONNU}).
 */
public class ListerValeursFiltreGestionnaire {

    public static final String FILTRE_INCONNU = "rapport.filtre.inconnu";

    private final List<ValeursDimension> dimensions;

    public ListerValeursFiltreGestionnaire(List<ValeursDimension> dimensions) {
        this.dimensions = List.copyOf(dimensions);
    }

    @ReferentielBorne
    public List<ValeurFiltreVue> traiter(ListerValeursFiltreRequete requete) {
        return dimensions.stream().filter(dimension -> dimension.dimensions().contains(requete.filtre())).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("filtre", FILTRE_INCONNU))
                .valeurs(requete.locataire(), requete.filtre());
    }
}
