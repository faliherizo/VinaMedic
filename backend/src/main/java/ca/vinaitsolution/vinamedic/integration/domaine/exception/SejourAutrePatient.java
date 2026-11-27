package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le séjour transmis appartient à un autre patient que celui du message : jamais de rattachement silencieux. */
public class SejourAutrePatient extends RegleMetierViolee {

    public static final String CODE = "integration.sejour.autre-patient";

    public SejourAutrePatient() {
        super(CODE);
    }
}
