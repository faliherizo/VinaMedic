package ca.vinaitsolution.vinamedic.configuration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La dernière version est déjà publiée : rien à publier (MT-06 b, règle 3). */
public class AucunBrouillon extends RegleMetierViolee {

    public static final String CODE = "configuration.formulaire.aucun-brouillon";

    public AucunBrouillon() {
        super(CODE);
    }
}
