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
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PeriodeSession;

import java.time.Instant;
import java.util.Optional;

/**
 * Connexion par compte local (DV-4.3, DV-4.5, ADR 0039). Tout refus est le même {@link ConnexionRefusee} ; un compte introuvable ou
 * qui ne peut s'authentifier coûte une vérification factice, pour que le temps de réponse ne révèle rien. Argon2id (permis compris)
 * s'exécute AVANT l'unité de travail (API4) : ni le verrou du compte ni une connexion du pool ne sont tenus pendant l'attente d'un
 * permis ou le calcul. L'unité relit ensuite le compte verrouillé et consigne l'issue : des essais concurrents comptent chacun leur
 * échec (CA-3) ; elle rend son résultat au lieu de lever le refus, pour que l'échec consigné ne soit pas annulé avec elle.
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

    /** Issue de la vérification faite hors transaction, et l'empreinte vérifiée. */
    private record Verification(EmpreinteMotDePasse empreinte, boolean estValide) {
    }

    public OuvrirSessionLocaleGestionnaire(CodesLocataires codes, RechercheCompteLocal recherche, CompteLocalRepository comptes,
                                           Services services) {
        this.codes = codes;
        this.recherche = recherche;
        this.comptes = comptes;
        this.services = services;
    }

    public SessionLocaleVue traiter(OuvrirSessionLocaleCommande commande) {
        Instant maintenant = services.horloge().maintenant();
        Optional<CompteTrouve> trouve = codes.actifParCode(commande.organisation().valeur())
                .flatMap(locataire -> recherche.rechercher(locataire, commande.identifiant()))
                .filter(candidat -> candidat.compte().peutSAuthentifier(maintenant));
        if (trouve.isEmpty()) {
            services.hachage().verifierFactice(commande.motDePasse());
            throw new ConnexionRefusee();
        }
        EmpreinteMotDePasse empreinte = trouve.get().compte().etat().empreinte().orElseThrow();
        boolean estValide = services.hachage().verifier(commande.motDePasse(), empreinte);
        return services.unite().executer(() -> consigner(trouve.get(), commande, new Verification(empreinte, estValide)))
                .orElseThrow(ConnexionRefusee::new);
    }

    /**
     * Sous le verrou du compte, l'issue de la vérification faite hors transaction est consignée — si le compte n'a pas changé entre-temps
     * (mot de passe redéfini, délai d'attente imposé par un essai concurrent) ; sinon le refus n'est pas compté.
     */
    private Optional<SessionLocaleVue> consigner(CompteTrouve trouve, OuvrirSessionLocaleCommande commande, Verification verification) {
        Instant maintenant = services.horloge().maintenant();
        Optional<CompteLocal> inchange = comptes.chargerPourModification(trouve.compte().locataire(), trouve.compte().utilisateur())
                .filter(compte -> compte.peutSAuthentifier(maintenant) && compte.etat().empreinte().equals(Optional.of(verification.empreinte())));
        if (inchange.isEmpty()) {
            return Optional.empty();
        }
        CompteLocal compte = inchange.get();
        if (!verification.estValide()) {
            compte.enregistrerEchec(maintenant, trouve.parametres());
            comptes.enregistrer(compte);
            return Optional.empty();
        }
        compte.enregistrerSucces();
        comptes.enregistrer(compte);
        PeriodeSession periode = services.sessions().charger(compte.locataire())
                .orElseGet(() -> ParametresSession.parDefaut(compte.locataire())).periode(maintenant);
        return Optional.of(services.emetteur().emettre(compte.locataire(), commande.identifiant(), compte.etat().generation(), periode));
    }
}
