package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le modèle est désactivé : aucune note ne s'en génère plus (422). */
public class ModeleInactif extends RegleMetierViolee {

    public static final String CODE = "intervention.modele.inactif";

    public ModeleInactif() {
        super(CODE);
    }
}
