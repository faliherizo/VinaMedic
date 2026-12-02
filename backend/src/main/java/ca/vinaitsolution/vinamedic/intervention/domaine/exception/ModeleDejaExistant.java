package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Un autre modèle du tenant porte déjà ce code : 409. */
public class ModeleDejaExistant extends ConflitMetier {

    public static final String CODE = "intervention.modele.code-existant";

    public ModeleDejaExistant() {
        super(CODE);
    }
}
