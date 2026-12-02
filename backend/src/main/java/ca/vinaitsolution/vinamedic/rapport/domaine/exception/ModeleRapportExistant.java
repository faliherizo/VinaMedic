package ca.vinaitsolution.vinamedic.rapport.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Un autre modèle du tenant porte ce code : 409. */
public class ModeleRapportExistant extends ConflitMetier {

    public static final String CODE = "rapport.modele.code-existant";

    public ModeleRapportExistant() {
        super(CODE);
    }
}
