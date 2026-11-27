package ca.vinaitsolution.vinamedic.commun.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Sessions ouvertes par compte local (module identite, ADR 0039) : une session n'est valable que pour la génération en vigueur. */
public interface SessionsLocales {

    /**
     * Le compte local de ce sujet existe-t-il, avec cette génération ? Faux dès que le mot de passe a changé depuis l'ouverture de
     * la session, ou si le compte a disparu.
     */
    boolean estEnVigueur(LocataireId locataire, String sujet, int generation);
}
