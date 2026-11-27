package ca.vinaitsolution.vinamedic.patient.domaine.entite;

import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantPatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantProtege;

import java.util.Objects;

/** Identifiant d'un patient (entité de l'agrégat {@link Patient}). */
public final class IdentifiantPatient {

    private final IdentifiantPatientId id;
    private final IdentifiantProtege protege;

    public IdentifiantPatient(IdentifiantPatientId id, IdentifiantProtege protege) {
        this.id = Objects.requireNonNull(id, "id");
        this.protege = Objects.requireNonNull(protege, "protege");
    }

    public IdentifiantPatientId id() {
        return id;
    }

    public IdentifiantProtege protege() {
        return protege;
    }
}
