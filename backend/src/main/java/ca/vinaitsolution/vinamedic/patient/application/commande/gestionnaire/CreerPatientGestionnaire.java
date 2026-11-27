package ca.vinaitsolution.vinamedic.patient.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.commande.CreerPatientCommande;
import ca.vinaitsolution.vinamedic.patient.application.port.ChiffrementIdentifiants;
import ca.vinaitsolution.vinamedic.patient.application.validator.CreationPatientValidee;
import ca.vinaitsolution.vinamedic.patient.application.validator.CreerPatientValidator;
import ca.vinaitsolution.vinamedic.patient.domaine.entite.Patient;
import ca.vinaitsolution.vinamedic.patient.domaine.port.PatientRepository;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantPatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantProtege;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentitePatient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurMasquee;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurProtegee;

/** Crée un patient (ST-13) : valide, protège chaque identifiant (chiffrement, empreinte, masque), enregistre. */
public class CreerPatientGestionnaire {

    private final CreerPatientValidator validator;
    private final ChiffrementIdentifiants chiffrement;
    private final PatientRepository patients;
    private final GenerateurIdentifiant generateur;

    public CreerPatientGestionnaire(CreerPatientValidator validator, ChiffrementIdentifiants chiffrement,
                                    PatientRepository patients, GenerateurIdentifiant generateur) {
        this.validator = validator;
        this.chiffrement = chiffrement;
        this.patients = patients;
        this.generateur = generateur;
    }

    public PatientId traiter(CreerPatientCommande commande) {
        CreationPatientValidee demande = validator.valider(commande);
        IdentitePatient identite = new IdentitePatient(new PatientId(generateur.nouveau()), commande.locataire());
        Patient patient = Patient.creer(identite, demande.etatCivil());
        demande.identifiants().forEach(identifiant -> patient.ajouterIdentifiant(
                new IdentifiantPatientId(generateur.nouveau()), proteger(commande.locataire(), identifiant)));
        patients.ajouter(patient);
        return patient.id();
    }

    private IdentifiantProtege proteger(LocataireId locataire, CreationPatientValidee.Identifiant identifiant) {
        TypeIdentifiantRef type = identifiant.type().ref();
        String valeur = identifiant.valeurNormalisee();
        ValeurProtegee protegee = new ValeurProtegee(chiffrement.chiffrer(locataire, type, valeur),
                chiffrement.empreinte(locataire, type, valeur),
                ValeurMasquee.de(valeur, identifiant.type().caracteresVisibles()));
        return new IdentifiantProtege(type, identifiant.installation(), protegee, identifiant.type().estUnique());
    }
}
