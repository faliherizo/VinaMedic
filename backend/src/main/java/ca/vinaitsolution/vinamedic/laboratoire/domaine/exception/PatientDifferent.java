package ca.vinaitsolution.vinamedic.laboratoire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le résultat appartient à un autre patient : jamais de déplacement silencieux. */
public class PatientDifferent extends RegleMetierViolee {

    public static final String CODE = "laboratoire.resultat.patient-different";

    public PatientDifferent() {
        super(CODE);
    }
}
