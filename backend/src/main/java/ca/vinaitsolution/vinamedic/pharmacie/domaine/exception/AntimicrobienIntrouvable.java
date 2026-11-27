package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Antimicrobien absent ou d'un autre tenant : 404, sans distinguer les deux cas. */
public class AntimicrobienIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "pharmacie.antimicrobien.introuvable";

    public AntimicrobienIntrouvable() {
        super(CODE);
    }
}
