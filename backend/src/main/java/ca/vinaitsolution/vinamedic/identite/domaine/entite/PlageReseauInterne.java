package ca.vinaitsolution.vinamedic.identite.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PlageReseauId;

import java.util.Objects;

/** Plage d'adresses du réseau de l'établissement (EF-33) : une connexion qui en vient n'exige pas de second facteur. */
public record PlageReseauInterne(PlageReseauId id, LocataireId locataire, PlageReseau plage, String libelle) {

    public static final String CHAMP_LIBELLE = "libelle";
    public static final String LIBELLE_INVALIDE = "identite.reseau.libelle-invalide";
    static final int LIBELLE_MAXIMAL = 100;

    public PlageReseauInterne {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(plage, "plage");
        libelle = libelle(libelle);
    }

    /** Libellé saisi, sans espaces aux extrémités ; 1 à {@value #LIBELLE_MAXIMAL} caractères. */
    public static String libelle(String saisi) {
        if (saisi == null || saisi.isBlank() || saisi.strip().length() > LIBELLE_MAXIMAL) {
            throw ValidationEchouee.surLeChamp(CHAMP_LIBELLE, LIBELLE_INVALIDE);
        }
        return saisi.strip();
    }
}
