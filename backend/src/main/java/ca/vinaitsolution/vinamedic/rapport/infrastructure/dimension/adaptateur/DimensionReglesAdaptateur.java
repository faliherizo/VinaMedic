package ca.vinaitsolution.vinamedic.rapport.infrastructure.dimension.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.RegleLecture;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.ValeursDimension;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ValeurFiltreVue;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Règles de dépistage du tenant (decision), par code (VM-15b) ; lues par pages de 100, au plus {@value #PAGES_MAXIMALES}. */
@Component
public class DimensionReglesAdaptateur implements ValeursDimension {

    static final int PAGES_MAXIMALES = 5;
    private static final int TAILLE = 100;

    private final RegleLecture regles;

    public DimensionReglesAdaptateur(RegleLecture regles) {
        this.regles = regles;
    }

    @Override
    public Set<String> dimensions() {
        return Set.of("regles");
    }

    @Override
    public List<ValeurFiltreVue> valeurs(LocataireId locataire, String dimension) {
        List<ValeurFiltreVue> valeurs = new ArrayList<>();
        for (int page = 1; page <= PAGES_MAXIMALES; page++) {
            Page<RegleVue> lue = regles.lister(locataire, new Pagination(page, TAILLE));
            lue.elements().forEach(regle -> valeurs.add(new ValeurFiltreVue(regle.code(), regle.libelles())));
            if (page >= lue.totalPages()) {
                break;
            }
        }
        return valeurs;
    }
}
