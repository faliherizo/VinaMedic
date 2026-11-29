package ca.vinaitsolution.vinamedic.suivi.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NomListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;

import java.util.Objects;

/** Création d'une liste de travail (EF-09) : nom et portée validés à la frontière. */
public record CreerListeTravailCommande(LocataireId locataire, NomListe nom, PorteeListe portee, Acteur auteur) {

    public CreerListeTravailCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(auteur, "auteur");
    }
}
