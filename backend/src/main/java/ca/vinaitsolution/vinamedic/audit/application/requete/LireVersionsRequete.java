package ca.vinaitsolution.vinamedic.audit.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Versions d'un objet : famille et objet requis (400 par champ). */
public record LireVersionsRequete(LocataireId locataire, Optional<String> famille, Optional<String> objet, Pagination pagination) {
}
