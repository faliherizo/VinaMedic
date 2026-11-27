package ca.vinaitsolution.vinamedic.commun.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Nom affiché d'une personne du tenant, pour nommer l'auteur d'une version (ADR 0040) ; vide si aucun compte ne porte ce sujet. */
public interface AnnuaireAuteurs {

    Optional<String> nomAffiche(LocataireId locataire, Acteur auteur);
}
