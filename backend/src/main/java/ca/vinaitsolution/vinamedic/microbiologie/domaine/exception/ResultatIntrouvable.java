package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le résultat de laboratoire auquel rattacher l'antibiogramme n'a pas été reçu (défense : le laboratoire le reçoit d'abord). */
public class ResultatIntrouvable extends RegleMetierViolee {

    public static final String CODE = "microbiologie.resultat.introuvable";

    public ResultatIntrouvable() {
        super(CODE);
    }
}
