package ca.vinaitsolution.vinamedic.patient.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantPatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;

import java.util.Optional;

/** Demande d'affichage en clair d'un identifiant, par un acteur, avec un motif éventuel. */
public record DemasquerIdentifiantRequete(LocataireId locataire, Acteur acteur, Cible cible, Optional<String> motif) {

    /** Patient et identifiant visés. */
    public record Cible(PatientId patient, IdentifiantPatientId identifiant) {
    }
}
