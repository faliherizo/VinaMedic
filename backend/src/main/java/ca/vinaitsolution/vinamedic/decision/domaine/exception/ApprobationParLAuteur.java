package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Quatre yeux (P6) : l'auteur d'une version ne l'approuve pas lui-même (422). */
public class ApprobationParLAuteur extends RegleMetierViolee {

    public static final String CODE = "decision.regle.approbation-par-l-auteur";

    public ApprobationParLAuteur() {
        super(CODE);
    }
}
