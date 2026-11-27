package ca.vinaitsolution.vinamedic.identite.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.identite.api.dto.SessionLocaleReponse;
import ca.vinaitsolution.vinamedic.identite.application.commande.SessionLocaleCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.FermerSessionsLocalesGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.RenouvelerSessionLocaleGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Session locale ouverte (ADR 0039), réservée à son titulaire : renouvellement après activité (échéance = délai d'inactivité du
 * tenant) et déconnexion côté serveur, qui ferme toutes ses sessions locales.
 */
@RestController
@RequestMapping(ConnexionLocaleController.RACINE)
public class SessionLocaleController {

    private final ContexteLocataire locataire;
    private final ContexteUtilisateur utilisateur;
    private final RenouvelerSessionLocaleGestionnaire renouvellement;
    private final FermerSessionsLocalesGestionnaire fermeture;

    public SessionLocaleController(ContexteLocataire locataire, ContexteUtilisateur utilisateur,
                                   RenouvelerSessionLocaleGestionnaire renouvellement, FermerSessionsLocalesGestionnaire fermeture) {
        this.locataire = locataire;
        this.utilisateur = utilisateur;
        this.renouvellement = renouvellement;
        this.fermeture = fermeture;
    }

    @PostMapping("/renouvellement")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionLocaleReponse renouveler() {
        SessionLocaleVue session = renouvellement.traiter(commande());
        return new SessionLocaleReponse(session.jeton(), session.expireLe());
    }

    @PostMapping("/deconnexion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deconnecter() {
        fermeture.traiter(commande());
    }

    private SessionLocaleCommande commande() {
        return new SessionLocaleCommande(locataire.locataireId(), new SujetUtilisateur(utilisateur.acteur().sujet()));
    }
}
