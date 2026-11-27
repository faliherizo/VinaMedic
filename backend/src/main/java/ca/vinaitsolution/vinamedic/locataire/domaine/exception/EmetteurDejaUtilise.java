package ca.vinaitsolution.vinamedic.locataire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Un émetteur désigne un seul tenant (ADR 0036). */
public class EmetteurDejaUtilise extends ConflitMetier {

    public static final String CODE = "locataire.fournisseur.emetteur-deja-utilise";

    public EmetteurDejaUtilise() {
        super(CODE);
    }
}
