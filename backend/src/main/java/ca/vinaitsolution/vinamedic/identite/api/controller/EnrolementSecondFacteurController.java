package ca.vinaitsolution.vinamedic.identite.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.identite.api.dto.CodesSecoursReponse;
import ca.vinaitsolution.vinamedic.identite.api.dto.ConfirmationEnrolementDemande;
import ca.vinaitsolution.vinamedic.identite.api.dto.EnrolementReponse;
import ca.vinaitsolution.vinamedic.identite.application.commande.ConfirmerEnrolementCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.DemarrerEnrolementCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.ConfirmerEnrolementGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DemarrerEnrolementGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.vue.EnrolementVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeVerification;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Enrôlement du second facteur depuis une session ouverte (ADR 0045) : clé, URL {@code otpauth} et QR rendus une seule fois ; le
 * premier code juste l'active et rend les codes de secours, une seule fois.
 */
@RestController
@RequestMapping(SecondFacteurController.RACINE + "/enrolement")
public class EnrolementSecondFacteurController {

    private final ContexteLocataire locataire;
    private final ContexteUtilisateur utilisateur;
    private final DemarrerEnrolementGestionnaire demarrage;
    private final ConfirmerEnrolementGestionnaire confirmation;

    public EnrolementSecondFacteurController(ContexteLocataire locataire, ContexteUtilisateur utilisateur,
                                             DemarrerEnrolementGestionnaire demarrage, ConfirmerEnrolementGestionnaire confirmation) {
        this.locataire = locataire;
        this.utilisateur = utilisateur;
        this.demarrage = demarrage;
        this.confirmation = confirmation;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnrolementReponse demarrer() {
        EnrolementVue vue = demarrage.traiter(new DemarrerEnrolementCommande(locataire.locataireId(), sujet()));
        return new EnrolementReponse(vue.cle(), vue.uri(), vue.qr());
    }

    @PostMapping("/confirmation")
    public CodesSecoursReponse confirmer(@RequestBody ConfirmationEnrolementDemande corps) {
        return new CodesSecoursReponse(confirmation.traiter(new ConfirmerEnrolementCommande(locataire.locataireId(), sujet(),
                new CodeVerification(corps.code()))).codes());
    }

    private SujetUtilisateur sujet() {
        return new SujetUtilisateur(utilisateur.acteur().sujet());
    }
}
