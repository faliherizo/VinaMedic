package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le destinataire n'est pas un compte actif du tenant habilité à gérer les listes de travail : 422. */
public class DestinataireNonHabilite extends RegleMetierViolee {

    public static final String CODE = "suivi.suivi.destinataire-non-habilite";

    public DestinataireNonHabilite() {
        super(CODE);
    }
}
