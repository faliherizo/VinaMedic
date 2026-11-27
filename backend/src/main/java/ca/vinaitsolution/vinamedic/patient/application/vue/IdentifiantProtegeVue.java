package ca.vinaitsolution.vinamedic.patient.application.vue;

import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurChiffree;

/** Valeur chiffrée d'un identifiant et son type, lue pour un démasquage autorisé. */
public record IdentifiantProtegeVue(TypeIdentifiantRef type, ValeurChiffree valeur) {
}
