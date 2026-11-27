package ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.identite.application.commande.DefinirParametresSessionCommande;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.DelaiInactivite;

/** Définit le délai d'inactivité du tenant (B.8.3, ST-25) ; effet à la prochaine lecture par le client. */
public class DefinirParametresSessionGestionnaire {

    private final ParametresSessionRepository parametres;

    public DefinirParametresSessionGestionnaire(ParametresSessionRepository parametres) {
        this.parametres = parametres;
    }

    @ModificationConfiguration(domaine = "identite.session.definir")
    public void traiter(DefinirParametresSessionCommande commande) {
        parametres.enregistrer(new ParametresSession(commande.locataire(), DelaiInactivite.saisi(commande.inactiviteMinutes())));
    }
}
