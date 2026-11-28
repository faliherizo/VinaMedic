package ca.vinaitsolution.vinamedic.pharmacie.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeJours;

import java.util.UUID;

/** Administrations d'un usager du tenant sur une période (jours inclus, bornes facultatives), paginées. */
public record ListerAdministrationsPatientRequete(LocataireId locataire, UUID patient, PeriodeJours periode,
                                                  Pagination pagination) {
}
