package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Un utilisateur désactivé ne se désactive pas une seconde fois. */
public class UtilisateurDejaDesactive extends RegleMetierViolee {

    public static final String CODE = "identite.utilisateur.deja-desactive";

    public UtilisateurDejaDesactive() {
        super(CODE);
    }
}
