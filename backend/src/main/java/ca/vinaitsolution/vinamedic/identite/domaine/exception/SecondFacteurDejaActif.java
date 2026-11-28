package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/**
 * Le second facteur est déjà actif : l'administrateur doit le réinitialiser avant un nouvel enrôlement.
 */
public class SecondFacteurDejaActif extends ConflitMetier {

    public static final String CODE = "identite.second-facteur.deja-actif";

    public SecondFacteurDejaActif() {
        super(CODE);
    }
}
