package ca.vinaitsolution.vinamedic.consommation.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Une conversion existe déjà entre ces deux unités, dans un sens ou dans l'autre : elle ne se redéfinit pas (ajout seul). */
public class ConversionDejaDefinie extends ConflitMetier {

    public static final String CODE = "consommation.conversion.deja-definie";

    public ConversionDejaDefinie() {
        super(CODE);
    }
}
