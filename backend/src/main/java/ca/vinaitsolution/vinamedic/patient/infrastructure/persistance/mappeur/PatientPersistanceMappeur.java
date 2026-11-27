package ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.patient.domaine.entite.IdentifiantPatient;
import ca.vinaitsolution.vinamedic.patient.domaine.entite.Patient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.SexeRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurProtegee;
import ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.enregistrement.IdentifiantPatientEnregistrement;
import ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.enregistrement.PatientEnregistrement;

import java.util.Base64;

/** Agrégat → enregistrements (le module ne relit pas l'agrégat dans le squelette : aucune modification n'existe encore). */
public final class PatientPersistanceMappeur {

    private PatientPersistanceMappeur() {
    }

    public static PatientEnregistrement patient(Patient patient) {
        return new PatientEnregistrement(patient.locataire().valeur(), patient.id().valeur(),
                patient.etatCivil().nom().nom(), patient.etatCivil().nom().prenom(),
                patient.etatCivil().nom().nomNormalise(), patient.etatCivil().dateNaissance().valeur(),
                patient.etat().name(), patient.etatCivil().sexe().map(SexeRef::valeur).orElse(null));
    }

    public static IdentifiantPatientEnregistrement identifiant(IdentifiantPatient identifiant) {
        ValeurProtegee valeur = identifiant.protege().valeur();
        IdentifiantPatientEnregistrement.Protection protection = new IdentifiantPatientEnregistrement.Protection(
                Base64.getDecoder().decode(valeur.chiffree().encodee()),
                Base64.getDecoder().decode(valeur.empreinte().encodee()), valeur.masque().longueur(),
                valeur.masque().suffixe());
        return new IdentifiantPatientEnregistrement(identifiant.id().valeur(),
                identifiant.protege().type().valeur(),
                identifiant.protege().installation().map(InstallationRef::valeur).orElse(null), protection,
                identifiant.protege().estUnique());
    }
}
