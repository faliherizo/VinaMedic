package ca.vinaitsolution.vinamedic.identite.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.identite.api.dto.CodesSecoursReponse;
import ca.vinaitsolution.vinamedic.identite.api.dto.ConfirmationEnrolementDemande;
import ca.vinaitsolution.vinamedic.identite.api.mappeur.ReauthentificationMappeur;
import ca.vinaitsolution.vinamedic.identite.application.commande.ConfirmerEnrolementCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.ConfirmerEnrolementGestionnaire;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeVerification;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Confirmation de l'enrôlement (ADR 0045) : le premier code juste, depuis une plage interne et après ressaisie du mot de passe,
 * active le second facteur et rend les codes de secours, une seule fois.
 */
@RestController
@RequestMapping(SecondFacteurController.RACINE + "/enrolement/confirmation")
public class ConfirmationEnrolementController {

    private final ContexteLocataire locataire;
    private final ContexteUtilisateur utilisateur;
    private final ContexteSession session;
    private final ConfirmerEnrolementGestionnaire confirmation;

    public ConfirmationEnrolementController(ContexteLocataire locataire, ContexteUtilisateur utilisateur, ContexteSession session,
                                            ConfirmerEnrolementGestionnaire confirmation) {
        this.locataire = locataire;
        this.utilisateur = utilisateur;
        this.session = session;
        this.confirmation = confirmation;
    }

    @PostMapping
    public CodesSecoursReponse confirmer(@RequestBody ConfirmationEnrolementDemande corps, HttpServletRequest requete) {
        return new CodesSecoursReponse(confirmation.traiter(new ConfirmerEnrolementCommande(locataire.locataireId(),
                new SujetUtilisateur(utilisateur.acteur().sujet()), new CodeVerification(corps.code()),
                ReauthentificationMappeur.preuve(session, corps.motDePasse(), requete.getRemoteAddr()))).codes());
    }
}
