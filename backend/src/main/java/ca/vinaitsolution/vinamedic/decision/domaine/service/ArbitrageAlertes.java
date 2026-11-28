package ca.vinaitsolution.vinamedic.decision.domaine.service;

import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.SituationCle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Dédoublonnage d'un constat (EF-11, ADR 0048) : une alerte ouverte par usager × règle est actualisée (et réarmée si son report
 * est échu) ; sans alerte ouverte, une clôture plus récente que le délai de réarmement fait taire le constat ; sinon une alerte
 * est émise.
 */
public final class ArbitrageAlertes {

    /** Issue d'un constat sur une clé. */
    public sealed interface Issue {
    }

    /** Aucune alerte ouverte, délai écoulé : alerte à ajouter. */
    public record Emise(Alerte alerte) implements Issue {
    }

    /** Alerte ouverte actualisée ; {@code rearmee} si elle est redevenue « nouvelle ». */
    public record Actualisee(Alerte alerte, boolean rearmee) implements Issue {
    }

    /** Clôture trop récente : le constat n'alerte pas. */
    public record Ignoree() implements Issue {
    }

    /** Ce qu'il faut savoir du constat : sa clé et son identifiant si une alerte naît, la règle, le jour et l'instant. */
    public record Constat(Alerte.Identite identiteSiEmise, Emission emission, int delaiRearmementJours, LocalDate jour,
                          Instant maintenant) {

        public Constat {
            Objects.requireNonNull(identiteSiEmise, "identiteSiEmise");
            Objects.requireNonNull(emission, "emission");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(maintenant, "maintenant");
        }
    }

    private ArbitrageAlertes() {
    }

    public static Issue arbitrer(SituationCle situation, Constat constat) {
        if (situation.ouverte().isPresent()) {
            Alerte ouverte = situation.ouverte().get();
            return new Actualisee(ouverte, ouverte.constater(constat.emission(), constat.jour(), constat.maintenant()));
        }
        boolean delaiEnCours = situation.derniereCloture()
                .filter(cloture -> constat.jour().isBefore(cloture.plusDays(constat.delaiRearmementJours()))).isPresent();
        if (delaiEnCours) {
            return new Ignoree();
        }
        return new Emise(Alerte.emettre(constat.identiteSiEmise(), constat.emission(), constat.jour(), constat.maintenant()));
    }
}
