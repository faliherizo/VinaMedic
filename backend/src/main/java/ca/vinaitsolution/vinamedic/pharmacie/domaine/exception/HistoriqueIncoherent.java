package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/**
 * Plus d'une ligne en vigueur pour la même administration chez la source : l'historique contredit ses invariants (ajout unique,
 * clôture unique). Le message est mis en quarantaine à ce motif plutôt que d'échouer sans explication.
 */
public class HistoriqueIncoherent extends ConflitMetier {

    public static final String CODE = "pharmacie.administration.historique-incoherent";

    public HistoriqueIncoherent() {
        super(CODE);
    }
}
