package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** L'historique de l'intervention compte déjà son nombre maximal d'entrées (100) : 422. */
public class HistoriqueComplet extends RegleMetierViolee {

    public static final String CODE = "intervention.historique.complet";

    public HistoriqueComplet() {
        super(CODE);
    }
}
