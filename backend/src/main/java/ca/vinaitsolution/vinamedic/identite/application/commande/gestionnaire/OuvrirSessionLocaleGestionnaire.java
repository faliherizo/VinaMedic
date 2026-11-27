package ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.identite.application.commande.OuvrirSessionLocaleCommande;
import ca.vinaitsolution.vinamedic.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinamedic.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinamedic.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinamedic.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal.CompteTrouve;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Connexion par compte local (DV-4.3, DV-4.5, ADR 0039). Tout refus est le même {@link ConnexionRefusee} ; un compte introuvable ou
 * qui ne peut s'authentifier coûte une vérification factice, pour que le temps de réponse ne révèle rien. Le compte est relu
 * verrouillé dans une unité de travail : des essais concurrents comptent chacun leur échec, le N-ième verrouille (CA-3). L'unité
 * rend son résultat au lieu de lever le refus, pour que l'échec consigné ne soit pas annulé avec elle.
 */
public class OuvrirSessionLocaleGestionnaire {

    private final CodesLocataires codes;
    private final RechercheCompteLocal recherche;
    private final CompteLocalRepository comptes;
    private final Services services;

    /** Hachage, émission de la session (échéance : délai d'inactivité du tenant), unité de travail et horloge injectés. */
    public record Services(HachageMotDePasse hachage, EmetteurSessionLocale emetteur, ParametresSessionRepository sessions,
                           UniteDeTravail unite, Horloge horloge) {
    }

    public OuvrirSessionLocaleGestionnaire(CodesLocataires codes, RechercheCompteLocal recherche, CompteLocalRepository comptes,
                                           Services services) {
        this.codes = codes;
        this.recherche = recherche;
        this.comptes = comptes;
        this.services = services;
    }

    public SessionLocaleVue traiter(OuvrirSessionLocaleCommande commande) {
        Optional<CompteTrouve> trouve = codes.actifParCode(commande.organisation().valeur())
                .flatMap(locataire -> recherche.rechercher(locataire, commande.identifiant()));
        Optional<SessionLocaleVue> session = trouve.isEmpty() ? Optional.empty()
                : services.unite().executer(() -> authentifier(trouve.get(), commande));
        if (trouve.isEmpty()) {
            services.hachage().verifierFactice(commande.motDePasse());
        }
        return session.orElseThrow(ConnexionRefusee::new);
    }

    private Optional<SessionLocaleVue> authentifier(CompteTrouve trouve, OuvrirSessionLocaleCommande commande) {
        Instant maintenant = services.horloge().maintenant();
        Optional<CompteLocal> verrouille = comptes.chargerPourModification(trouve.compte().locataire(), trouve.compte().utilisateur())
                .filter(compte -> compte.peutSAuthentifier(maintenant));
        if (verrouille.isEmpty()) {
            services.hachage().verifierFactice(commande.motDePasse());
            return Optional.empty();
        }
        CompteLocal compte = verrouille.get();
        if (!services.hachage().verifier(commande.motDePasse(), compte.etat().empreinte().orElseThrow())) {
            compte.enregistrerEchec(maintenant, trouve.parametres());
            comptes.enregistrer(compte);
            return Optional.empty();
        }
        compte.enregistrerSucces();
        comptes.enregistrer(compte);
        Duration duree = services.sessions().charger(compte.locataire()).orElseGet(() -> ParametresSession.parDefaut(compte.locataire()))
                .inactivite().duree();
        return Optional.of(services.emetteur().emettre(compte.locataire(), commande.identifiant(), compte.etat().generation(), duree));
    }
}
