package ca.vinaitsolution.vinamedic.pharmacie.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

/** Un antimicrobien du tenant et sa version courante (ETag, ADR 0040). */
public record LireAntimicrobienRequete(LocataireId locataire, AntimicrobienId id) {
}
