package ca.vinaitsolution.vinamedic.rapport.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le tenant compte déjà 200 modèles de rapport : 422. */
public class ModelesRapportComplets extends RegleMetierViolee {

    public static final String CODE = "rapport.modele.limite-atteinte";

    public ModelesRapportComplets() {
        super(CODE);
    }
}
