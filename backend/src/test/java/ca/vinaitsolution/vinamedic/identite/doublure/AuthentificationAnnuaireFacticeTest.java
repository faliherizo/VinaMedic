package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresAnnuaire;

import java.util.UUID;

/** Le contrat du port {@link AuthentificationAnnuaire} contre la doublure (son pendant réel : OpenLDAP en LDAPS). */
class AuthentificationAnnuaireFacticeTest implements AuthentificationAnnuaireContrat {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    private static AuthentificationAnnuaireFactice peuple() {
        return new AuthentificationAnnuaireFactice().inscrire(IDENTIFIANT, MOT_DE_PASSE, GROUPE).inscrireAmbigu(AMBIGU);
    }

    @Override
    public AuthentificationAnnuaire annuaire() {
        return peuple();
    }

    @Override
    public AuthentificationAnnuaire annuaireEnPanne() {
        AuthentificationAnnuaireFactice enPanne = peuple();
        enPanne.tomberEnPanne();
        return enPanne;
    }

    @Override
    public ParametresAnnuaire.Configuration configuration() {
        return AnnuaireFabrique.configuration("annuaire.cisss.local", 636);
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }
}
