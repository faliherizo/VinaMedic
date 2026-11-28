package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Une autre règle du tenant porte déjà ce code (409). */
public class CodeRegleDejaUtilise extends ConflitMetier {

    public static final String CODE = "decision.regle.code-deja-utilise";

    public CodeRegleDejaUtilise() {
        super(CODE);
    }
}
