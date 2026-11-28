package ca.vinaitsolution.vinamedic.identite.application;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.ControlerDebitGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DefinirMotDePasseGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DefinirParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DemanderReinitialisationGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.EmettreLienReinitialisationGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.FermerSessionsLocalesGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.OuvrirCompteLocalGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.OuvrirSessionLocaleGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.RenouvelerSessionLocaleGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.port.EnvoiLienReinitialisation;
import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinamedic.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinamedic.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LireParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LirePolitiqueMotDePasseGestionnaire;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinamedic.identite.doublure.CodesLocatairesFixes;
import ca.vinaitsolution.vinamedic.identite.doublure.ConnexionLocaleMemoire;
import ca.vinaitsolution.vinamedic.identite.doublure.EmetteurSessionLocaleFactice;
import ca.vinaitsolution.vinamedic.identite.doublure.GenerateurJetonReinitialisationFactice;
import ca.vinaitsolution.vinamedic.identite.doublure.HachageMotDePasseFactice;
import ca.vinaitsolution.vinamedic.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinamedic.identite.doublure.IdentiteMemoire;
import ca.vinaitsolution.vinamedic.identite.doublure.ParametresSessionMemoire;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/** Banc des gestionnaires de la connexion locale : doublures des suites de contrat, horloge réglable. */
final class ConnexionLocaleBanc {

    static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    static final CodeOrganisation ORGANISATION = new CodeOrganisation("cisss-cn");
    static final String BON = "Hopital-2026";

    final IdentiteMemoire identite = new IdentiteMemoire();
    final ConnexionLocaleMemoire locale = new ConnexionLocaleMemoire();
    final ParametresSessionMemoire sessions = new ParametresSessionMemoire();
    final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-11-27T15:00:00Z"));
    final HachageMotDePasseFactice hachage = new HachageMotDePasseFactice();
    /** Calculs Argon2 faits pendant une unité de travail (verrou du compte tenu) : il n'en faut aucun (API4). */
    int calculsSousVerrou;
    /** Ce qu'une autre requête fait pendant la vérification d'un mot de passe (concurrence simulée). */
    Runnable pendantLaVerification = () -> { };
    final GenerateurJetonReinitialisationFactice generateur = new GenerateurJetonReinitialisationFactice();
    final CodesLocatairesFixes codes = new CodesLocatairesFixes().inscrire(ORGANISATION.valeur(), TENANT, true);
    final List<String> envois = new ArrayList<>();
    /** Clés dont le quota est épuisé (doublure de la limite de débit). */
    final Set<CleDebit> epuisees = new HashSet<>();
    final UniteComptee unite = new UniteComptee();
    /** Envoi qui échoue (panne du courriel) : la demande doit tout de même se terminer normalement. */
    boolean estEnvoiEnPanne;

    /** Unité de travail exécutée sur place ; compte ses exécutions. */
    static final class UniteComptee implements UniteDeTravail {

        int executions;
        boolean estEnCours;

        @Override
        public <T> T executer(Supplier<T> traitement) {
            executions++;
            estEnCours = true;
            try {
                return traitement.get();
            } finally {
                estEnCours = false;
            }
        }
    }

    private final LimiteDebit limite = cle -> epuisees.contains(cle) ? Optional.of(Duration.ofSeconds(30)) : Optional.empty();

    private final EnvoiLienReinitialisation envoi = (courriel, organisation, jeton, validite) -> {
        if (estEnvoiEnPanne) {
            throw new IllegalStateException("courriel indisponible");
        }
        envois.add(courriel.reveler() + "|" + organisation.valeur() + "|" + jeton.reveler() + "|" + validite.toMinutes());
    };

    /** Hachage qui note les calculs faits pendant une unité de travail. */
    private final HachageMotDePasse hachageObserve = new HachageMotDePasse() {
        @Override
        public EmpreinteMotDePasse hacher(MotDePasse motDePasse) {
            noter();
            return hachage.hacher(motDePasse);
        }

        @Override
        public boolean verifier(MotDePasse motDePasse, EmpreinteMotDePasse empreinte) {
            noter();
            pendantLaVerification.run();
            return hachage.verifier(motDePasse, empreinte);
        }

        @Override
        public void verifierFactice(MotDePasse motDePasse) {
            noter();
            hachage.verifierFactice(motDePasse);
        }

        private void noter() {
            calculsSousVerrou += unite.estEnCours ? 1 : 0;
        }
    };

    private final EmetteurSessionLocaleFactice emetteur = new EmetteurSessionLocaleFactice(horloge, Duration.ofHours(8));

    /** Mot de passe redéfini par une autre requête pendant un calcul (concurrence simulée) : le compte n'est plus celui vérifié. */
    int sessionsEmises() {
        return emetteur.emissions();
    }

    void redefinirLeMotDePasse(Utilisateur utilisateur, String motDePasse) {
        CompteLocal compte = locale.charger(TENANT, utilisateur.id()).orElseThrow();
        compte.definirMotDePasse(hachage.hacher(new MotDePasse(motDePasse)));
        locale.enregistrer(compte);
    }

    Utilisateur inscrire(String sujet) {
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(TENANT, sujet);
        identite.ajouter(utilisateur);
        return utilisateur;
    }

    void activer() {
        locale.enregistrer(new ParametresConnexionLocale(TENANT, true, 3, 15, 15, 8));
    }

    /** Utilisateur actif, connexion locale active, compte local doté du mot de passe {@value #BON}. */
    Utilisateur compteAvecMotDePasse(String sujet) {
        activer();
        Utilisateur utilisateur = inscrire(sujet);
        CompteLocal compte = CompteLocal.ouvrir(utilisateur, new CourrielCompte(sujet + "@cisss.qc.ca"));
        compte.definirMotDePasse(hachage.hacher(new MotDePasse(BON)));
        locale.enregistrer(compte);
        return utilisateur;
    }

    String jetonNumero(int numero) {
        return GenerateurJetonReinitialisationFactice.jetonNumero(numero);
    }

    String empreinteDuJeton(int numero) {
        return generateur.empreinte(new JetonReinitialisation(jetonNumero(numero)));
    }

    SujetUtilisateur sujet(String valeur) {
        return new SujetUtilisateur(valeur);
    }

    private RechercheCompteLocal recherche() {
        return new RechercheCompteLocal(locale, identite, locale);
    }

    private EmettreLienReinitialisationGestionnaire emettre() {
        return new EmettreLienReinitialisationGestionnaire(locale, generateur, envoi, horloge);
    }

    OuvrirSessionLocaleGestionnaire ouverture() {
        return new OuvrirSessionLocaleGestionnaire(codes, recherche(), locale,
                new OuvrirSessionLocaleGestionnaire.Services(hachageObserve, emetteur, sessions, unite, horloge));
    }

    DemanderReinitialisationGestionnaire demande() {
        return new DemanderReinitialisationGestionnaire(codes, recherche(), locale,
                new DemanderReinitialisationGestionnaire.Emission(emettre(), limite, horloge));
    }

    DefinirMotDePasseGestionnaire definition() {
        return new DefinirMotDePasseGestionnaire(new DefinirMotDePasseGestionnaire.Donnees(locale, identite, locale, locale),
                new DefinirMotDePasseGestionnaire.Services(codes, generateur, hachageObserve, unite, horloge));
    }

    OuvrirCompteLocalGestionnaire ouvertureCompte() {
        return new OuvrirCompteLocalGestionnaire(locale, identite, locale, new OuvrirCompteLocalGestionnaire.Emission(emettre(), codes));
    }

    FermerSessionsLocalesGestionnaire fermeture() {
        return new FermerSessionsLocalesGestionnaire(identite, locale, unite);
    }

    RenouvelerSessionLocaleGestionnaire renouvellement() {
        return new RenouvelerSessionLocaleGestionnaire(recherche(), sessions, emetteur, horloge);
    }

    ControlerDebitGestionnaire debit() {
        return new ControlerDebitGestionnaire(limite);
    }

    DefinirParametresConnexionLocaleGestionnaire parametres() {
        return new DefinirParametresConnexionLocaleGestionnaire(locale);
    }

    LireParametresConnexionLocaleGestionnaire lectureParametres() {
        return new LireParametresConnexionLocaleGestionnaire(locale);
    }

    LirePolitiqueMotDePasseGestionnaire politique() {
        return new LirePolitiqueMotDePasseGestionnaire(codes, locale);
    }
}
