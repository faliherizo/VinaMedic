package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Une autre liste du tenant porte déjà ce nom : 409. */
public class NomListeDejaUtilise extends ConflitMetier {

    public static final String CODE = "suivi.liste-travail.nom-deja-utilise";

    public NomListeDejaUtilise() {
        super(CODE);
    }
}
