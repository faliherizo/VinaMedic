package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.AuthentificationRefusee;

/**
 * Connexion locale refusée (VM-02, CA-2) : organisation, compte ou mot de passe faux, compte verrouillé ou désactivé, mode local
 * inactif — même réponse, pour ne rien révéler (anti-énumération).
 */
public class ConnexionRefusee extends AuthentificationRefusee {

    public static final String CODE = "identite.connexion.refusee";

    public ConnexionRefusee() {
        super(CODE);
    }
}
