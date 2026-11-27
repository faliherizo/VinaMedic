package ca.vinaitsolution.vinamedic.patient.application.vue;

import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;

/** Ce que le module patient doit savoir d'un type d'identifiant, traduit dans son vocabulaire (couche anticorruption). */
public record TypeIdentifiantPatientVue(TypeIdentifiantRef ref, boolean exigeInstallation, int caracteresVisibles,
                                        boolean estUnique, boolean exigeMotifDemasquage) {
}
