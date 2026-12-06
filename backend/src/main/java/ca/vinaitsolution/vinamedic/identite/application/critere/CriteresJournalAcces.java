package ca.vinaitsolution.vinamedic.identite.application.critere;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EvenementAcces;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Filtres du journal des accès (EF-34, VM-21), combinés par ET : natures (OU entre elles, toutes si vide), sujet exact, période
 * semi-ouverte {@code [depuis, avant[}, bornes calculées à la frontière de l'API dans le fuseau du service.
 */
public record CriteresJournalAcces(Set<EvenementAcces.Nature> natures, Optional<String> sujet, Optional<Periode> periode) {

    public static final CriteresJournalAcces AUCUN = new CriteresJournalAcces(Set.of(), Optional.empty(), Optional.empty());

    /** Période semi-ouverte ; un côté non saisi vaut l'époque Unix ou le 31 décembre 9999 (bornes admises par PostgreSQL). */
    public record Periode(Instant depuis, Instant avant) {

        public Periode {
            Objects.requireNonNull(depuis, "depuis");
            Objects.requireNonNull(avant, "avant");
        }
    }

    public CriteresJournalAcces {
        natures = Set.copyOf(Objects.requireNonNull(natures, "natures"));
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(periode, "periode");
    }
}
