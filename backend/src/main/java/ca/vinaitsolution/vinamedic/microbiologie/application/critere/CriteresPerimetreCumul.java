package ca.vinaitsolution.vinamedic.microbiologie.application.critere;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PeriodeAnalyse;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Population d'un antibiogramme cumulé remise au port de lecture (R-1 à R-3 de VM-14) : période, installations, types de spécimen,
 * organismes (vides : pas de filtre), spécimens de dépistage exclus et, si un filtre d'unité est demandé, les intervalles de
 * présence des séjours dans ces unités (une liste vide ne retient alors aucun isolat).
 */
public record CriteresPerimetreCumul(PeriodeAnalyse periode, Set<UUID> installations, Set<UUID> typesSpecimen, Set<UUID> organismes,
                             Set<UUID> specimensExclus, Optional<List<PresenceUniteVue>> presences) {

    public CriteresPerimetreCumul {
        Objects.requireNonNull(periode, "periode");
        installations = Set.copyOf(installations);
        typesSpecimen = Set.copyOf(typesSpecimen);
        organismes = Set.copyOf(organismes);
        specimensExclus = Set.copyOf(specimensExclus);
        presences = presences.map(List::copyOf);
    }

    /** Périmètre de la période seule, sans filtre ni exclusion. */
    public static CriteresPerimetreCumul de(PeriodeAnalyse periode) {
        return new CriteresPerimetreCumul(periode, Set.of(), Set.of(), Set.of(), Set.of(), Optional.empty());
    }
}
