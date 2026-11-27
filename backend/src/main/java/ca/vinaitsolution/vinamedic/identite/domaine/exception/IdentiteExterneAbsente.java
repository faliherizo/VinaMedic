package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La session ne vient pas du fournisseur d'identité du tenant. */
public class IdentiteExterneAbsente extends RegleMetierViolee {

    public static final String CODE = "identite.externe.absente";

    public IdentiteExterneAbsente() {
        super(CODE);
    }
}
