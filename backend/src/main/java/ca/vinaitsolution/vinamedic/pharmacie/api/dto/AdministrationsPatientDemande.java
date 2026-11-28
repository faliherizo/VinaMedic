package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.time.LocalDate;

/** Filtres de la liste des administrations d'un usager : période de jours inclusifs (bornes facultatives), page. */
public record AdministrationsPatientDemande(LocalDate du, LocalDate au, Integer page, Integer taille) {
}
