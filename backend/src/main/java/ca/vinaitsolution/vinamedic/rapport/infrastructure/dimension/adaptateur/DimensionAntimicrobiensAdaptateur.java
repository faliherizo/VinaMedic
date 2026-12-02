package ca.vinaitsolution.vinamedic.rapport.infrastructure.dimension.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.ValeursDimension;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ValeurFiltreVue;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Antimicrobiens du référentiel (pharmacie) — molécules de la consommation, antimicrobiens de la résistance — et leurs classes ATC
 * distinctes (VM-15b). Le référentiel est lu par pages de 100, au plus {@value #PAGES_MAXIMALES} pages.
 */
@Component
public class DimensionAntimicrobiensAdaptateur implements ValeursDimension {

    static final int PAGES_MAXIMALES = 10;
    private static final int TAILLE = 100;

    private final AntimicrobienLecture referentiel;
    private final Horloge horloge;

    public DimensionAntimicrobiensAdaptateur(AntimicrobienLecture referentiel, Horloge horloge) {
        this.referentiel = referentiel;
        this.horloge = horloge;
    }

    @Override
    public Set<String> dimensions() {
        return Set.of("molecules", "antimicrobiens", "classesAtc");
    }

    @Override
    public List<ValeurFiltreVue> valeurs(LocataireId locataire, String dimension) {
        List<AntimicrobienVue> antimicrobiens = antimicrobiens(locataire);
        if ("classesAtc".equals(dimension)) {
            return antimicrobiens.stream().map(AntimicrobienVue::classeAtc).distinct().sorted()
                    .map(classe -> new ValeurFiltreVue(classe, Map.of())).toList();
        }
        return antimicrobiens.stream().map(DimensionAntimicrobiensAdaptateur::valeur).toList();
    }

    /** « Pipéracilline-tazobactam (P/T) » dans chaque langue du référentiel ; la valeur est le code. */
    private static ValeurFiltreVue valeur(AntimicrobienVue antimicrobien) {
        Map<String, String> libelles = new HashMap<>();
        antimicrobien.libelles().forEach((langue, libelle) -> libelles.put(langue, libelle + " (" + antimicrobien.abreviation() + ")"));
        return new ValeurFiltreVue(antimicrobien.code(), libelles);
    }

    private List<AntimicrobienVue> antimicrobiens(LocataireId locataire) {
        List<AntimicrobienVue> tous = new ArrayList<>();
        for (int page = 1; page <= PAGES_MAXIMALES; page++) {
            Page<AntimicrobienVue> lue = referentiel.lister(locataire, horloge.aujourdhui(), new Pagination(page, TAILLE));
            tous.addAll(lue.elements());
            if (page >= lue.totalPages()) {
                break;
            }
        }
        return tous;
    }
}
