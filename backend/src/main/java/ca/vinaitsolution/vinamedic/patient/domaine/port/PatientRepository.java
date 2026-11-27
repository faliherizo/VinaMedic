package ca.vinaitsolution.vinamedic.patient.domaine.port;

import ca.vinaitsolution.vinamedic.patient.domaine.entite.Patient;

/** Sauvegarde de l'agrégat Patient (le tenant est celui de l'agrégat). */
public interface PatientRepository {

    /** @throws ca.vinaitsolution.vinamedic.patient.domaine.exception.IdentifiantDejaAttribue si un identifiant unique est pris */
    void ajouter(Patient patient);
}
