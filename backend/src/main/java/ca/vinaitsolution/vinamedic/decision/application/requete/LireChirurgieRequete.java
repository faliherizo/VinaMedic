package ca.vinaitsolution.vinamedic.decision.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;

/** Un cas chirurgical et sa version courante. */
public record LireChirurgieRequete(LocataireId locataire, ChirurgieId id) {
}
