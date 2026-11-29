package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Jugement d'une chirurgie par une règle d'antibioprophylaxie et, s'il est non conforme, son motif (EF-28). */
public record Jugement(Conformite conformite, Optional<Motif> motif) {

    public static final Jugement CONFORME = new Jugement(Conformite.CONFORME, Optional.empty());
    public static final Jugement SANS_OBJET = new Jugement(Conformite.SANS_OBJET, Optional.empty());

    public Jugement {
        Objects.requireNonNull(conformite, "conformite");
        Objects.requireNonNull(motif, "motif");
        if ((conformite == Conformite.NON_CONFORME) != motif.isPresent()) {
            throw new IllegalArgumentException("Seul un jugement non conforme porte un motif");
        }
    }

    public static Jugement nonConforme(Motif motif) {
        return new Jugement(Conformite.NON_CONFORME, Optional.of(motif));
    }
}
