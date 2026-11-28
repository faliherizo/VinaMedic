package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/**
 * Le contenu conservé d'un message en quarantaine ne se déchiffre plus (version de clé inconnue, clé maîtresse changée, contenu
 * altéré) : le message ne peut pas être rejoué ; la source doit le renvoyer. Rien du contenu ni de la cause n'est révélé.
 */
public class ContenuIndechiffrable extends ConflitMetier {

    public static final String CODE = "integration.message.contenu-indechiffrable";

    public ContenuIndechiffrable() {
        super(CODE);
    }
}
