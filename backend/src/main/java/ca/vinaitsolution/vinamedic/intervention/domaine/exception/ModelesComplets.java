package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le tenant compte déjà le nombre maximal de modèles (200) : 422. */
public class ModelesComplets extends RegleMetierViolee {

    public static final String CODE = "intervention.modele.limite-atteinte";

    public ModelesComplets() {
        super(CODE);
    }
}
