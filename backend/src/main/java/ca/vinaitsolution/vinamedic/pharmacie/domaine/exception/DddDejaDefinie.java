package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Une DDD existe déjà pour cette voie à cette date d'effet : une révision prend une autre date (EF-19). */
public class DddDejaDefinie extends ConflitMetier {

    public static final String CODE = "pharmacie.ddd.deja-definie";

    public DddDejaDefinie() {
        super(CODE);
    }
}
