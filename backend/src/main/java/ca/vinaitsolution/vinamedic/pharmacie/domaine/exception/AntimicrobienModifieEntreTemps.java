package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Une autre écriture a modifié l'antimicrobien depuis sa lecture (verrou optimiste, ADR 0041) : relire puis recommencer. */
public class AntimicrobienModifieEntreTemps extends ConflitMetier {

    public static final String CODE = "pharmacie.antimicrobien.modifie-entretemps";

    public AntimicrobienModifieEntreTemps() {
        super(CODE);
    }
}
