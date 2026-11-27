package ca.vinaitsolution.vinamedic.identite.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.DelaiInactivite;

import java.util.Objects;

/** Paramètres de session d'un tenant (B.8.3, ST-25) : un seul jeu par tenant, remplacé d'un bloc. */
public record ParametresSession(LocataireId locataire, DelaiInactivite inactivite) {

    public ParametresSession {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(inactivite, "inactivite");
    }

    /** Paramètres d'un tenant qui n'en a pas encore défini. */
    public static ParametresSession parDefaut(LocataireId locataire) {
        return new ParametresSession(locataire, DelaiInactivite.DEFAUT);
    }
}
