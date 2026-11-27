package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Un utilisateur de ce sujet existe déjà dans le tenant. */
public class SujetDejaInscrit extends ConflitMetier {

    public static final String CODE = "identite.utilisateur.sujet-deja-inscrit";

    public SujetDejaInscrit() {
        super(CODE);
    }
}
