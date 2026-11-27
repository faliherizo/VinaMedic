package ca.vinaitsolution.vinamedic.laboratoire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Un code reçu n'a aucune correspondance en vigueur pour le système source : jamais de valeur par défaut. */
public class CorrespondanceAbsente extends RegleMetierViolee {

    public static final String SPECIMEN = "laboratoire.correspondance.specimen-absente";
    public static final String ORGANISME = "laboratoire.correspondance.organisme-absente";

    private CorrespondanceAbsente(String code) {
        super(code);
    }

    public static CorrespondanceAbsente specimen() {
        return new CorrespondanceAbsente(SPECIMEN);
    }

    public static CorrespondanceAbsente organisme() {
        return new CorrespondanceAbsente(ORGANISME);
    }
}
