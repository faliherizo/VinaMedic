package ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.identite.application.requete.LireParametresConnexionLocaleRequete;
import ca.vinaitsolution.vinamedic.identite.application.vue.ParametresConnexionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresConnexionLocaleRepository;

import java.util.Optional;

/** Paramètres de la connexion locale du tenant, ou ceux par défaut (inactive) s'il n'en a pas défini. */
public class LireParametresConnexionLocaleGestionnaire {

    private final ParametresConnexionLocaleRepository parametres;

    public LireParametresConnexionLocaleGestionnaire(ParametresConnexionLocaleRepository parametres) {
        this.parametres = parametres;
    }

    /** Toujours présent : un tenant sans réglage a la connexion locale inactive. */
    public Optional<ParametresConnexionLocaleVue> traiter(LireParametresConnexionLocaleRequete requete) {
        ParametresConnexionLocale courants = parametres.charger(requete.locataire())
                .orElseGet(() -> ParametresConnexionLocale.parDefaut(requete.locataire()));
        return Optional.of(new ParametresConnexionLocaleVue(courants.estActive(), courants.essaisMaximum(),
                courants.verrouillageMinutes(), courants.validiteLienMinutes(), courants.longueurMinimale()));
    }
}
