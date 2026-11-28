package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/**
 * Le rejeu contredit l'état du message : il est déjà traité (un message définitif n'est jamais retraité), ou son contenu n'a pas
 * été conservé (mis en exception avant VM-04 : la source doit le renvoyer).
 */
public final class MessageNonRejouable extends ConflitMetier {

    public static final String DEJA_TRAITE = "integration.message.non-rejouable";
    public static final String CONTENU_ABSENT = "integration.message.contenu-non-conserve";

    private MessageNonRejouable(String code) {
        super(code);
    }

    public static MessageNonRejouable dejaTraite() {
        return new MessageNonRejouable(DEJA_TRAITE);
    }

    public static MessageNonRejouable contenuAbsent() {
        return new MessageNonRejouable(CONTENU_ABSENT);
    }
}
