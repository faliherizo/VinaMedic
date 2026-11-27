package ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.identite.application.commande.RenouvelerSessionLocaleCommande;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinamedic.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal.CompteTrouve;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PeriodeSession;


/**
 * Renouvellement d'une session locale encore valide (B.8.3, ASVS V3.3.2) : le client le demande seulement s'il y a eu activité ; le
 * nouveau jeton garde la génération en vigueur et l'instant d'authentification d'origine, et expire au plus tôt du délai
 * d'inactivité et de la durée absolue. Au-delà de la durée absolue du tenant, ou si le compte, l'utilisateur ou le mode local n'est
 * plus actif, il est refusé : la personne s'authentifie de nouveau.
 */
public class RenouvelerSessionLocaleGestionnaire {

    private final RechercheCompteLocal recherche;
    private final ParametresSessionRepository sessions;
    private final EmetteurSessionLocale emetteur;
    private final Horloge horloge;

    public RenouvelerSessionLocaleGestionnaire(RechercheCompteLocal recherche, ParametresSessionRepository sessions,
                                               EmetteurSessionLocale emetteur, Horloge horloge) {
        this.recherche = recherche;
        this.sessions = sessions;
        this.emetteur = emetteur;
        this.horloge = horloge;
    }

    public SessionLocaleVue traiter(RenouvelerSessionLocaleCommande commande) {
        CompteTrouve trouve = recherche.rechercher(commande.locataire(), commande.sujet()).orElseThrow(ConnexionRefusee::new);
        PeriodeSession periode = sessions.charger(commande.locataire())
                .orElseGet(() -> ParametresSession.parDefaut(commande.locataire())).periode(commande.authentifieLe());
        if (periode.depasseLaDureeDuTenant(horloge.maintenant())) {
            throw new ConnexionRefusee();
        }
        return emetteur.emettre(commande.locataire(), commande.sujet(), trouve.compte().etat().generation(), periode);
    }
}
