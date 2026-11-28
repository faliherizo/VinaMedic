package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Un code reçu n'a aucune correspondance en vigueur pour le système source : jamais de valeur par défaut. */
public class CorrespondanceAbsente extends RegleMetierViolee {

    public static final String ANTIBIOTIQUE = "microbiologie.correspondance.antibiotique-absente";
    public static final String ORGANISME = "microbiologie.correspondance.organisme-absente";

    private CorrespondanceAbsente(String code) {
        super(code);
    }

    public static CorrespondanceAbsente antibiotique() {
        return new CorrespondanceAbsente(ANTIBIOTIQUE);
    }

    public static CorrespondanceAbsente organisme() {
        return new CorrespondanceAbsente(ORGANISME);
    }
}
