package ca.vinaitsolution.vinamedic.patient.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.domaine.entite.Patient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.DateNaissance;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.Empreinte;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.EtatCivil;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantPatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantProtege;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentitePatient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.NomPatient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurChiffree;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurMasquee;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurProtegee;

import java.time.LocalDate;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/** Fabrique de données de test du module patient. */
public final class PatientsFabrique {

    public static final TypeIdentifiantRef TYPE_NAS = new TypeIdentifiantRef(
            UUID.fromString("6a1d0c51-0000-4000-8000-0000000000a3"));

    private PatientsFabrique() {
    }

    public static Patient patient(LocataireId locataire) {
        return Patient.creer(new IdentitePatient(new PatientId(UUID.randomUUID()), locataire),
                new EtatCivil(new NomPatient("Tremblay", "Jeanne"), new DateNaissance(LocalDate.parse("1985-04-12"))));
    }

    public static IdentifiantProtege identifiant(TypeIdentifiantRef type, String valeur) {
        return identifiant(type, Optional.empty(), valeur);
    }

    public static IdentifiantProtege identifiant(TypeIdentifiantRef type, Optional<InstallationRef> installation,
                                                String valeur) {
        ValeurProtegee protegee = new ValeurProtegee(new ValeurChiffree(base64("chiffre:" + valeur)),
                new Empreinte(base64("empreinte:" + type.valeur() + ":" + valeur)), ValeurMasquee.de(valeur, 3));
        return new IdentifiantProtege(type, installation, protegee, true);
    }

    public static IdentifiantPatientId nouvelIdentifiant() {
        return new IdentifiantPatientId(UUID.randomUUID());
    }

    private static String base64(String texte) {
        return Base64.getEncoder().encodeToString(texte.getBytes());
    }
}
