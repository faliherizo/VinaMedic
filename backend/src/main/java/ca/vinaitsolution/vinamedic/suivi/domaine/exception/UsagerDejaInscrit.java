package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** L'usager figure déjà dans la liste : 409 (le modifier exige sa version). */
public class UsagerDejaInscrit extends ConflitMetier {

    public static final String CODE = "suivi.liste-travail.usager-deja-inscrit";

    public UsagerDejaInscrit() {
        super(CODE);
    }
}
