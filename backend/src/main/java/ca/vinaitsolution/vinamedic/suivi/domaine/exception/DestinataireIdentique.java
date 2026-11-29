package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le destinataire suit déjà l'usager : 422 (un transfert change de responsable). */
public class DestinataireIdentique extends RegleMetierViolee {

    public static final String CODE = "suivi.suivi.destinataire-identique";

    public DestinataireIdentique() {
        super(CODE);
    }
}
