package ca.vinaitsolution.vinamedic.patient.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Un patient n'a qu'un identifiant par type (et par installation pour un type de portée installation). */
public class IdentifiantEnDouble extends RegleMetierViolee {

    public static final String CODE = "patient.identifiant.en-double";

    public IdentifiantEnDouble() {
        super(CODE);
    }
}
