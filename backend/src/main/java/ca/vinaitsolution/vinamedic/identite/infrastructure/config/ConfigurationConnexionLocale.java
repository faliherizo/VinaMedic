package ca.vinaitsolution.vinamedic.identite.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.CleSessionLocale;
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
import ca.vinaitsolution.vinamedic.identite.infrastructure.transaction.adaptateur.UniteDeTravailIdentiteAdaptateur;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LireParametresConnexionLocaleGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LirePolitiqueMotDePasseGestionnaire;
import ca.vinaitsolution.vinamedic.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinamedic.identite.infrastructure.aleatoire.adaptateur.GenerateurJetonReinitialisationAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.courriel.adaptateur.EnvoiLienReinitialisationAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.cryptographie.adaptateur.HachageMotDePasseAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.jeton.adaptateur.EmetteurSessionLocaleAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.proprietes.ProprietesConnexionLocale;
import ca.vinaitsolution.vinamedic.notification.application.port.ExpediteurCourriel;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Connexion par compte local, politique de mot de passe et réinitialisation en libre-service (VM-02, ADR 0039). */
@Configuration
public class ConfigurationConnexionLocale {

    private final Horloge horloge;
    private final CodesLocataires codes;
    private final UniteDeTravail unite;

    public ConfigurationConnexionLocale(Horloge horloge, CodesLocataires codes, TransactionTemplate transactions) {
        this.unite = new UniteDeTravailIdentiteAdaptateur(transactions);
        this.horloge = horloge;
        this.codes = codes;
    }

    @Bean
    HachageMotDePasse hachageMotDePasse() {
        return new HachageMotDePasseAdaptateur();
    }

    @Bean
    GenerateurJetonReinitialisation generateurJetonReinitialisation() {
        return new GenerateurJetonReinitialisationAdaptateur(GenerateurJetonReinitialisationAdaptateur.SHA_256);
    }

    @Bean
    EmetteurSessionLocale emetteurSessionLocale(CleSessionLocale cle) {
        return new EmetteurSessionLocaleAdaptateur(cle, horloge);
    }

    /** Envois des liens hors de la requête ; fermé avec le contexte (envois en cours achevés). */
    @Bean(destroyMethod = "close")
    ExecutorService executeurLiensReinitialisation() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    @Bean
    EnvoiLienReinitialisation envoiLienReinitialisation(ExpediteurCourriel expediteur, MessageSource messages,
                                                        ProprietesConnexionLocale proprietes, Environment environnement) {
        if (proprietes.adresseApplication().isEmpty() && !environnement.matchesProfiles("local", "test")) {
            throw new IllegalStateException("Adresse publique de l'application absente : VINAMEDIC_ADRESSE_APPLICATION");
        }
        return new EnvoiLienReinitialisationAdaptateur(expediteur, messages, proprietes, executeurLiensReinitialisation());
    }

    @Bean
    RechercheCompteLocal rechercheCompteLocal(ParametresConnexionLocaleRepository parametres, UtilisateurRepository utilisateurs,
                                              CompteLocalRepository comptes) {
        return new RechercheCompteLocal(parametres, utilisateurs, comptes);
    }

    @Bean
    OuvrirSessionLocaleGestionnaire ouvrirSessionLocaleGestionnaire(RechercheCompteLocal recherche, CompteLocalRepository comptes,
                                                                    HachageMotDePasse hachage, EmetteurSessionLocale emetteur) {
        return new OuvrirSessionLocaleGestionnaire(codes, recherche, comptes,
                new OuvrirSessionLocaleGestionnaire.Services(hachage, emetteur, unite, horloge));
    }

    @Bean
    EmettreLienReinitialisationGestionnaire emettreLienReinitialisationGestionnaire(LienReinitialisationRepository liens,
                                                                                    GenerateurJetonReinitialisation generateur,
                                                                                    EnvoiLienReinitialisation envoi) {
        return new EmettreLienReinitialisationGestionnaire(liens, generateur, envoi, horloge);
    }

    @Bean
    DemanderReinitialisationGestionnaire demanderReinitialisationGestionnaire(RechercheCompteLocal recherche,
                                                                              LienReinitialisationRepository liens,
                                                                              EmettreLienReinitialisationGestionnaire emettre) {
        return new DemanderReinitialisationGestionnaire(codes, recherche, liens,
                new DemanderReinitialisationGestionnaire.Emission(emettre, horloge));
    }

    @Bean
    DefinirMotDePasseGestionnaire definirMotDePasseGestionnaire(DefinirMotDePasseGestionnaire.Donnees donnees,
                                                                GenerateurJetonReinitialisation generateur, HachageMotDePasse hachage) {
        return new DefinirMotDePasseGestionnaire(donnees,
                new DefinirMotDePasseGestionnaire.Services(codes, generateur, hachage, unite, horloge));
    }

    @Bean
    DefinirMotDePasseGestionnaire.Donnees donneesDefinitionMotDePasse(ParametresConnexionLocaleRepository parametres,
                                                                     UtilisateurRepository utilisateurs, CompteLocalRepository comptes,
                                                                     LienReinitialisationRepository liens) {
        return new DefinirMotDePasseGestionnaire.Donnees(parametres, utilisateurs, comptes, liens);
    }

    @Bean
    OuvrirCompteLocalGestionnaire ouvrirCompteLocalGestionnaire(ParametresConnexionLocaleRepository parametres,
                                                                UtilisateurRepository utilisateurs, CompteLocalRepository comptes,
                                                                EmettreLienReinitialisationGestionnaire emettre) {
        return new OuvrirCompteLocalGestionnaire(parametres, utilisateurs, comptes, new OuvrirCompteLocalGestionnaire.Emission(emettre, codes));
    }

    @Bean
    DefinirParametresConnexionLocaleGestionnaire definirParametresConnexionLocaleGestionnaire(
            ParametresConnexionLocaleRepository parametres) {
        return new DefinirParametresConnexionLocaleGestionnaire(parametres);
    }

    @Bean
    LireParametresConnexionLocaleGestionnaire lireParametresConnexionLocaleGestionnaire(ParametresConnexionLocaleRepository parametres) {
        return new LireParametresConnexionLocaleGestionnaire(parametres);
    }

    @Bean
    LirePolitiqueMotDePasseGestionnaire lirePolitiqueMotDePasseGestionnaire(ParametresConnexionLocaleRepository parametres) {
        return new LirePolitiqueMotDePasseGestionnaire(codes, parametres);
    }
}
