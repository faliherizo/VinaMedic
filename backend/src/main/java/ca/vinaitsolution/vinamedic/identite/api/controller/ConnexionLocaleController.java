package ca.vinaitsolution.vinamedic.identite.api.controller;

import ca.vinaitsolution.vinamedic.identite.api.dto.NouveauMotDePasseDemande;
import ca.vinaitsolution.vinamedic.identite.api.dto.ReglesMotDePasseReponse;
import ca.vinaitsolution.vinamedic.identite.api.dto.ReinitialisationDemande;
import ca.vinaitsolution.vinamedic.identite.api.dto.SessionLocaleDemande;
import ca.vinaitsolution.vinamedic.identite.api.dto.SessionLocaleReponse;
import ca.vinaitsolution.vinamedic.identite.application.commande.DefinirMotDePasseCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.DemanderReinitialisationCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.OuvrirSessionLocaleCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DefinirMotDePasseGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DemanderReinitialisationGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.OuvrirSessionLocaleGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.LirePolitiqueMotDePasseRequete;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LirePolitiqueMotDePasseGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Connexion par compte local et réinitialisation en libre-service (DV-4.3 à 4.7, VM-02). Routes publiques : on s'y connecte ; chaque
 * refus est une réponse unique qui ne révèle ni l'existence d'un compte ni celle d'une organisation.
 */
@RestController
@RequestMapping(ConnexionLocaleController.RACINE)
public class ConnexionLocaleController {

    public static final String RACINE = "/api/v1/connexion/locale";

    private final OuvrirSessionLocaleGestionnaire ouverture;
    private final DemanderReinitialisationGestionnaire demande;
    private final DefinirMotDePasseGestionnaire definition;
    private final LirePolitiqueMotDePasseGestionnaire politique;

    public ConnexionLocaleController(OuvrirSessionLocaleGestionnaire ouverture, DemanderReinitialisationGestionnaire demande,
                                     DefinirMotDePasseGestionnaire definition, LirePolitiqueMotDePasseGestionnaire politique) {
        this.ouverture = ouverture;
        this.demande = demande;
        this.definition = definition;
        this.politique = politique;
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionLocaleReponse ouvrir(@RequestBody SessionLocaleDemande corps) {
        SessionLocaleVue session = ouverture.traiter(new OuvrirSessionLocaleCommande(new CodeOrganisation(corps.organisation()),
                new SujetUtilisateur(corps.identifiant()), new MotDePasse(corps.motDePasse())));
        return new SessionLocaleReponse(session.jeton(), session.expireLe());
    }

    @PostMapping("/reinitialisations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void demander(@RequestBody ReinitialisationDemande corps) {
        demande.traiter(new DemanderReinitialisationCommande(new CodeOrganisation(corps.organisation()),
                new SujetUtilisateur(corps.identifiant())));
    }

    @PostMapping("/mot-de-passe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void definir(@RequestBody NouveauMotDePasseDemande corps) {
        definition.traiter(new DefinirMotDePasseCommande(new CodeOrganisation(corps.organisation()),
                new JetonReinitialisation(corps.jeton()), new MotDePasse(corps.motDePasse())));
    }

    @GetMapping("/politique")
    public ReglesMotDePasseReponse politique(@RequestParam String organisation) {
        return new ReglesMotDePasseReponse(politique.traiter(new LirePolitiqueMotDePasseRequete(new CodeOrganisation(organisation)))
                .orElseThrow().longueurMinimale());
    }
}
