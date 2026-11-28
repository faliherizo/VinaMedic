package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Deux messages ont ajouté en même temps une version au même isolat : le second est mis en exception, la source le renverra. */
public class ReceptionConcurrente extends ConflitMetier {

    public static final String CODE = "microbiologie.antibiogramme.reception-concurrente";

    public ReceptionConcurrente() {
        super(CODE);
    }
}
