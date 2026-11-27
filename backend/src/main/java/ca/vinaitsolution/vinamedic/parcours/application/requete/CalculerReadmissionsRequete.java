package ca.vinaitsolution.vinamedic.parcours.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.UUID;

/** Taux de réadmission demandé (ST-18) : installation, jours de sortie, délai (absent : 30 jours) et page du détail, tels que saisis. */
public record CalculerReadmissionsRequete(LocataireId locataire, UUID installation, LocalDate debut, LocalDate fin, Integer delaiJours,
                                          Pagination pagination) {
}
