package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;

/**
 * Port publié aux autres modules (ST-03 bis) : patients-jours d'une installation sur une période, bornes incluses. Convention :
 * le jour d'admission est compté, le jour de sortie ne l'est pas ; un séjour en cours compte jusqu'au dernier jour de la période.
 */
public interface PresenceSejours {

    long patientsJours(LocataireId locataire, String installationId, LocalDate debut, LocalDate fin);
}
