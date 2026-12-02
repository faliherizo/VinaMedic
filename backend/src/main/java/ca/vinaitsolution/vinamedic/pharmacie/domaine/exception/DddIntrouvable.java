package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucune DDD de cette voie à cette date d'effet : rien à annuler ni à corriger (ADR 0057). */
public class DddIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "pharmacie.ddd.introuvable";

    public DddIntrouvable() {
        super(CODE);
    }
}
