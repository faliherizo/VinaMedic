package ca.vinaitsolution.vinamedic.patient.doublure;

import ca.vinaitsolution.vinamedic.patient.domaine.entite.Patient;
import ca.vinaitsolution.vinamedic.patient.domaine.exception.IdentifiantDejaAttribue;
import ca.vinaitsolution.vinamedic.patient.domaine.port.PatientRepository;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantProtege;

import java.util.ArrayList;
import java.util.List;

/** Doublure en mémoire : mêmes garanties d'unicité que l'index PostgreSQL (suite de contrat commune). */
public final class PatientRepositoryMemoire implements PatientRepository {

    private final List<Patient> patients = new ArrayList<>();

    @Override
    public void ajouter(Patient patient) {
        boolean pris = patient.identifiants().stream().anyMatch(nouveau -> patients.stream()
                .filter(existant -> existant.locataire().equals(patient.locataire()))
                .flatMap(existant -> existant.identifiants().stream())
                .anyMatch(existant -> memeValeurUnique(existant.protege(), nouveau.protege())));
        if (pris) {
            throw new IdentifiantDejaAttribue();
        }
        patients.add(patient);
    }

    public List<Patient> patients() {
        return List.copyOf(patients);
    }

    private static boolean memeValeurUnique(IdentifiantProtege existant, IdentifiantProtege nouveau) {
        return existant.estUnique() && nouveau.estUnique() && existant.memeTypeEtPortee(nouveau)
                && existant.valeur().empreinte().equals(nouveau.valeur().empreinte());
    }
}
