package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RefusTemporaire;

import java.time.Duration;

/**
 * VinaSign injoignable, en erreur, ou cachet rendu non conforme (VM-13e, ADR 0062, R-11, R-12) : la note n'est pas signée, le PDF
 * n'est pas produit ; refus temporaire (503, {@code Retry-After}), jamais une signature partielle.
 */
public class VinaSignIndisponible extends RefusTemporaire {

    public static final String CODE = "intervention.note.vinasign-indisponible";
    static final Duration REPRISE = Duration.ofSeconds(30);

    public VinaSignIndisponible() {
        super(CODE, REPRISE);
    }
}
