package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Code de rôle déjà pris dans le tenant. */
public class CodeRoleDejaUtilise extends ConflitMetier {

    public static final String CODE = "identite.role.code-deja-utilise";

    public CodeRoleDejaUtilise() {
        super(CODE);
    }
}
