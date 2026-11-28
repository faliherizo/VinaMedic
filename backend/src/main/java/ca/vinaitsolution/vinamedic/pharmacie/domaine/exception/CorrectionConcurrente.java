package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/**
 * Deux messages corrigent au même moment la même administration : la clôture est unique en base, le second message est mis en
 * quarantaine (motif stable) et se rejoue ensuite contre la ligne désormais en vigueur.
 */
public class CorrectionConcurrente extends ConflitMetier {

    public static final String CODE = "pharmacie.administration.correction-concurrente";

    public CorrectionConcurrente() {
        super(CODE);
    }
}
