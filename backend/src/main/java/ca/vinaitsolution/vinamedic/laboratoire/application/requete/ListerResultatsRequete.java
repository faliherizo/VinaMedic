package ca.vinaitsolution.vinamedic.laboratoire.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.UUID;

public record ListerResultatsRequete(LocataireId locataire, UUID patient, Pagination pagination) {
}
