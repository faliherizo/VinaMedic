package ca.vinaitsolution.vinamedic.patient.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.domaine.exception.IdentifiantEnDouble;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.EtatCivil;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.EtatIdentite;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantPatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantProtege;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentitePatient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Patient régional d'un tenant (EF-023) et ses identifiants typés (EF-024). Invariant : au plus un identifiant par type et
 * par portée. Aucune valeur d'identifiant n'y est en clair.
 */
public final class Patient {

    private final IdentitePatient identite;
    private final EtatCivil etatCivil;
    private final EtatIdentite etat;
    private final List<IdentifiantPatient> identifiants;

    public Patient(IdentitePatient identite, EtatCivil etatCivil, EtatIdentite etat,
                   List<IdentifiantPatient> identifiants) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.etatCivil = Objects.requireNonNull(etatCivil, "etatCivil");
        this.etat = Objects.requireNonNull(etat, "etat");
        this.identifiants = new ArrayList<>(identifiants);
    }

    /** Un patient saisi ou reçu reste provisoire tant que son identité n'est pas rapprochée d'une source maîtresse. */
    public static Patient creer(IdentitePatient identite, EtatCivil etatCivil) {
        return new Patient(identite, etatCivil, EtatIdentite.PROVISOIRE, List.of());
    }

    public void ajouterIdentifiant(IdentifiantPatientId id, IdentifiantProtege protege) {
        if (identifiants.stream().anyMatch(existant -> existant.protege().memeTypeEtPortee(protege))) {
            throw new IdentifiantEnDouble();
        }
        identifiants.add(new IdentifiantPatient(id, protege));
    }

    public PatientId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    public EtatCivil etatCivil() {
        return etatCivil;
    }

    public EtatIdentite etat() {
        return etat;
    }

    public List<IdentifiantPatient> identifiants() {
        return List.copyOf(identifiants);
    }
}
