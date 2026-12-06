package ca.vinaitsolution.vinamedic.intervention.application.critere;

import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.FiltresInterventions;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Filtres de la liste (EF-13, EF-04) : usager, filtres combinés (types, résultats, période), en attente seulement (aucun résultat) ;
 * {@code parmiUsagers} est l'ensemble d'usagers que le filtre d'unité a résolu (absent : aucun filtre d'unité ; présent et vide :
 * aucun usager ne répond).
 */
public record CriteresInterventions(Optional<UUID> patient, FiltresInterventions filtres, boolean estEnAttente,
                                    Optional<Set<UUID>> parmiUsagers) {

    public static final CriteresInterventions AUCUN = new CriteresInterventions(Optional.empty(), FiltresInterventions.AUCUN, false,
            Optional.empty());

    public CriteresInterventions {
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(filtres, "filtres");
        parmiUsagers = parmiUsagers.map(Set::copyOf);
    }

    /** L'usager répond-il au filtre d'unité résolu ? */
    public boolean retientUsager(UUID usager) {
        return parmiUsagers.map(usagers -> usagers.contains(usager)).orElse(true);
    }
}
