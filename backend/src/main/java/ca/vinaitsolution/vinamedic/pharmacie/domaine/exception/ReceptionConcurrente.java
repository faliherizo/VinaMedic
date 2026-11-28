package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/**
 * Deux messages ajoutent ou corrigent au même moment la même administration : l'ajout et la clôture sont uniques en base, le
 * second message est mis en quarantaine (motif stable) et se rejoue ensuite contre la ligne désormais en vigueur.
 */
public class ReceptionConcurrente extends ConflitMetier {

    public static final String CODE = "pharmacie.administration.reception-concurrente";

    public ReceptionConcurrente() {
        super(CODE);
    }
}
