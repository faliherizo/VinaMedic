package ca.vinaitsolution.vinamedic.identite.application;

import ca.vinaitsolution.vinamedic.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DefinirMotDePasseGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DefinirParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DemanderReinitialisationGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.EmettreLienReinitialisationGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.OuvrirCompteLocalGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.OuvrirSessionLocaleGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinamedic.identite.application.port.EnvoiLienReinitialisation;
import ca.vinaitsolution.vinamedic.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinamedic.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LireParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LirePolitiqueMotDePasseGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.JetonReinitialisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinamedic.identite.doublure.ConnexionLocaleMemoire;
import ca.vinaitsolution.vinamedic.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinamedic.identite.doublure.IdentiteMemoire;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Banc des gestionnaires de la connexion locale : doublures en mémoire, horloge réglable, hachage et jetons déterministes. */
final class ConnexionLocaleBanc {

    static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    static final CodeOrganisation ORGANISATION = new CodeOrganisation("cisss-cn");
    static final String BON = "Hopital-2026";

    final IdentiteMemoire identite = new IdentiteMemoire();
    final ConnexionLocaleMemoire locale = new ConnexionLocaleMemoire();
    final HorlogeReglable horloge = new HorlogeReglable();
    final HachageFactice hachage = new HachageFactice();
    final List<String> envois = new ArrayList<>();
    private int jetons;

    /** Horloge déplaçable. */
    static final class HorlogeReglable implements Horloge {

        Instant instant = Instant.parse("2026-11-27T15:00:00Z");

        @Override
        public Instant maintenant() {
            return instant;
        }

        @Override
        public LocalDate aujourdhui() {
            return LocalDate.ofInstant(instant, ZoneOffset.UTC);
        }

        void avancer(Duration duree) {
            instant = instant.plus(duree);
        }
    }

    /** Empreinte lisible ; compte les vérifications factices. */
    static final class HachageFactice implements HachageMotDePasse {

        int factices;

        @Override
        public EmpreinteMotDePasse hacher(MotDePasse motDePasse) {
            return new EmpreinteMotDePasse("h:" + motDePasse.reveler());
        }

        @Override
        public boolean verifier(MotDePasse motDePasse, EmpreinteMotDePasse empreinte) {
            return empreinte.valeur().equals("h:" + motDePasse.reveler());
        }

        @Override
        public void verifierFactice(MotDePasse motDePasse) {
            factices++;
        }
    }

    private final CodesLocataires codes = new CodesLocataires() {
        @Override
        public Optional<LocataireId> actifParCode(String code) {
            return ORGANISATION.valeur().equals(code) ? Optional.of(TENANT) : Optional.empty();
        }

        @Override
        public Optional<String> codeDe(LocataireId locataire) {
            return TENANT.equals(locataire) ? Optional.of(ORGANISATION.valeur()) : Optional.empty();
        }
    };

    private final GenerateurJetonReinitialisation generateur = new GenerateurJetonReinitialisation() {
        @Override
        public JetonReinitialisation nouveau() {
            jetons++;
            return new JetonReinitialisation(String.format("%043d", jetons));
        }

        @Override
        public String empreinte(JetonReinitialisation jeton) {
            return "e:" + jeton.reveler();
        }
    };

    /** Unité de travail exécutée sur place ; compte ses exécutions. */
    final UniteComptee unite = new UniteComptee();

    static final class UniteComptee implements UniteDeTravail {

        int executions;

        @Override
        public <T> T executer(Supplier<T> traitement) {
            executions++;
            return traitement.get();
        }
    }

    private final EnvoiLienReinitialisation envoi =(courriel, organisation, jeton, validite) ->
            envois.add(courriel.reveler() + "|" + organisation.valeur() + "|" + jeton.reveler() + "|" + validite.toMinutes());

    private final EmetteurSessionLocale emetteur = (locataire, sujet, generation) ->
            new SessionLocaleVue(locataire.valeur() + "/" + sujet.valeur() + "/" + generation, horloge.maintenant().plus(Duration.ofHours(8)));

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
        return String.format("%043d", numero);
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
                new OuvrirSessionLocaleGestionnaire.Services(hachage, emetteur, unite, horloge));
    }

    DemanderReinitialisationGestionnaire demande() {
        return new DemanderReinitialisationGestionnaire(codes, recherche(), locale,
                new DemanderReinitialisationGestionnaire.Emission(emettre(), horloge));
    }

    DefinirMotDePasseGestionnaire definition() {
        return new DefinirMotDePasseGestionnaire(new DefinirMotDePasseGestionnaire.Donnees(locale, identite, locale, locale),
                new DefinirMotDePasseGestionnaire.Services(codes, generateur, hachage, unite, horloge));
    }

    OuvrirCompteLocalGestionnaire ouvertureCompte() {
        return new OuvrirCompteLocalGestionnaire(locale, identite, locale, new OuvrirCompteLocalGestionnaire.Emission(emettre(), codes));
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
