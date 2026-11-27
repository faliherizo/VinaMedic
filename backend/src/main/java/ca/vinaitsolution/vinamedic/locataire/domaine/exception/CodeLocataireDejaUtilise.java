package ca.vinaitsolution.vinamedic.locataire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Code de tenant déjà inscrit sur la plateforme. */
public class CodeLocataireDejaUtilise extends ConflitMetier {

    public static final String CODE = "locataire.code-deja-utilise";

    public CodeLocataireDejaUtilise() {
        super(CODE);
    }
}
