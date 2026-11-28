package ca.vinaitsolution.vinamedic.decision.application.vue;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.util.Objects;

/**
 * Usager réservé dans la boîte du dépistage : sa cause, la séquence de son inscription (une réinscription l'avance) et le nombre
 * d'essais déjà en échec.
 */
public record UsagerADepisterVue(LocataireId locataire, PatientRef patient, String cause, long sequence, int essais) {

    public UsagerADepisterVue {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(cause, "cause");
    }
}
