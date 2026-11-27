package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Le code local est déjà celui d'un autre antimicrobien du tenant. */
public class CodeAntimicrobienDejaUtilise extends ConflitMetier {

    public static final String CODE = "pharmacie.antimicrobien.code-deja-utilise";

    public CodeAntimicrobienDejaUtilise() {
        super(CODE);
    }
}
