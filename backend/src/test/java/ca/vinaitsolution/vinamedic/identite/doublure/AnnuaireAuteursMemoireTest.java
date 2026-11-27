package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

class AnnuaireAuteursMemoireTest implements AnnuaireAuteursContrat {

    private final AnnuaireAuteursMemoire memoire = new AnnuaireAuteursMemoire();

    @Override
    public AnnuaireAuteurs annuaire() {
        return memoire;
    }

    @Override
    public void inscrire(LocataireId locataire, String sujet, String nomAffiche) {
        memoire.inscrire(locataire, sujet, nomAffiche);
    }
}
