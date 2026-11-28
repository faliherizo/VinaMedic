package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CaseCumulee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PeriodeAnalyse;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Antibiogramme cumulé calculé (VM-14) : période, seuil appliqué et version des paramètres, lignes (organismes et leurs premiers
 * isolats), colonnes (antimicrobiens) et cases ; libellés en vigueur résolus à la lecture (absents : valeur retirée du tenant).
 */
public record AntibiogrammeCumuleVue(PeriodeAnalyse periode, int seuilMinimal, long versionParametres,
                                     List<OrganismeCumule> organismes, List<AntimicrobienCumule> antimicrobiens,
                                     List<CaseCumulee> cases) {

    /** Ligne : organisme (valeur du catalogue des organismes) et nombre de ses premiers isolats. */
    public record OrganismeCumule(UUID id, Optional<String> code, Map<String, String> libelles, int isolats) {

        public OrganismeCumule {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(code, "code");
            libelles = Map.copyOf(libelles);
        }
    }

    /** Colonne : antimicrobien du référentiel (VM-01). */
    public record AntimicrobienCumule(String code, Optional<String> abreviation, Map<String, String> libelles,
                                      Optional<String> classeAtc) {

        public AntimicrobienCumule {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(abreviation, "abreviation");
            Objects.requireNonNull(classeAtc, "classeAtc");
            libelles = Map.copyOf(libelles);
        }
    }

    public AntibiogrammeCumuleVue {
        Objects.requireNonNull(periode, "periode");
        organismes = List.copyOf(organismes);
        antimicrobiens = List.copyOf(antimicrobiens);
        cases = List.copyOf(cases);
    }

    /** Nombre total de premiers isolats (toutes lignes). */
    public int premiersIsolats() {
        return organismes.stream().mapToInt(OrganismeCumule::isolats).sum();
    }
}
