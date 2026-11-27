package ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.identite.application.commande.SessionLocaleCommande;
import ca.vinaitsolution.vinamedic.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinamedic.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal.CompteTrouve;

import java.time.Duration;

/**
 * Renouvellement d'une session locale encore valide (B.8.3) : le client le demande seulement s'il y a eu activité ; le nouveau jeton
 * garde la génération en vigueur et expire au bout du délai d'inactivité du tenant. Une session dont le compte, l'utilisateur ou le
 * mode local n'est plus actif est refusée.
 */
public class RenouvelerSessionLocaleGestionnaire {

    private final RechercheCompteLocal recherche;
    private final ParametresSessionRepository sessions;
    private final EmetteurSessionLocale emetteur;

    public RenouvelerSessionLocaleGestionnaire(RechercheCompteLocal recherche, ParametresSessionRepository sessions,
                                               EmetteurSessionLocale emetteur) {
        this.recherche = recherche;
        this.sessions = sessions;
        this.emetteur = emetteur;
    }

    public SessionLocaleVue traiter(SessionLocaleCommande commande) {
        CompteTrouve trouve = recherche.rechercher(commande.locataire(), commande.sujet()).orElseThrow(ConnexionRefusee::new);
        Duration duree = sessions.charger(commande.locataire()).orElseGet(() -> ParametresSession.parDefaut(commande.locataire()))
                .inactivite().duree();
        return emetteur.emettre(commande.locataire(), commande.sujet(), trouve.compte().etat().generation(), duree);
    }
}
