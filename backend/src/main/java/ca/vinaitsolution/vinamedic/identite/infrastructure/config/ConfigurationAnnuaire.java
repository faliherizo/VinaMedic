package ca.vinaitsolution.vinamedic.identite.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.AjouterCorrespondanceGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.AjouterPlageGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.ConclureAuthentificationGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.ConfigurerAnnuaireGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.OuvrirSessionAnnuaireGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.RetirerCorrespondanceGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.RetirerPlageGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.port.AnnuaireLecture;
import ca.vinaitsolution.vinamedic.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinamedic.identite.application.port.ChaineJournalAccesLecture;
import ca.vinaitsolution.vinamedic.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinamedic.identite.application.port.EmpreinteJournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinamedic.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LireModesConnexionGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LireParametresAnnuaireGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.ListerCorrespondancesGroupeGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.ListerJournalAccesGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.ListerPlagesGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.VerifierJournalAccesGestionnaire;
import ca.vinaitsolution.vinamedic.identite.domaine.port.AttributionAnnuaireRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.CorrespondanceGroupeRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteAnnuaire;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinamedic.identite.infrastructure.annuaire.adaptateur.AuthentificationAnnuaireLdapsAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.annuaire.adaptateur.SecretsAnnuaireAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.empreinte.adaptateur.EmpreinteJournalAccesAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.proprietes.ProprietesAnnuaire;
import ca.vinaitsolution.vinamedic.identite.infrastructure.transaction.adaptateur.UniteDeTravailIdentiteAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Connexion par l'annuaire LDAPS de l'organisme, conclusion commune des deux modes (second facteur hors réseau) et administration de
 * l'annuaire et des plages internes (VM-06, ADR 0045).
 */
@Configuration
public class ConfigurationAnnuaire {

    private static final TypeReference<Map<String, String>> SECRETS = new TypeReference<>() {
    };

    private final Horloge horloge;
    private final CodesLocataires codes;
    private final TransactionTemplate transactions;

    public ConfigurationAnnuaire(Horloge horloge, CodesLocataires codes, TransactionTemplate transactions) {
        this.horloge = horloge;
        this.codes = codes;
        this.transactions = transactions;
    }

    /** Secrets des comptes de service, lus une fois du coffre ; un JSON illisible arrête le démarrage, sans citer la valeur. */
    @Bean
    SecretsAnnuaireAdaptateur secretsAnnuaire(ProprietesAnnuaire proprietes, JsonMapper json) {
        return new SecretsAnnuaireAdaptateur(secrets(proprietes.comptesService(), json));
    }

    static Map<UUID, String> secrets(String texte, JsonMapper json) {
        if (texte.isBlank()) {
            return Map.of();
        }
        try {
            return json.readValue(texte, SECRETS).entrySet().stream()
                    .collect(Collectors.toMap(entree -> UUID.fromString(entree.getKey()), Map.Entry::getValue));
        } catch (JacksonException | IllegalArgumentException illisible) {
            throw new IllegalStateException("VINAMEDIC_ANNUAIRE_COMPTES_SERVICE illisible : objet JSON {\"<UUID du tenant>\": \"<secret>\"}");
        }
    }

    @Bean
    AuthentificationAnnuaire authentificationAnnuaire(SecretsAnnuaireAdaptateur secrets, ProprietesAnnuaire proprietes) {
        return new AuthentificationAnnuaireLdapsAdaptateur(secrets, new AuthentificationAnnuaireLdapsAdaptateur.Reglages(
                new AuthentificationAnnuaireLdapsAdaptateur.Destinations(proprietes.reseauxPermis().stream().map(PlageReseau::lire).toList(),
                        Set.copyOf(proprietes.portsPermis())), proprietes.delaiConnexion(), proprietes.delaiReponse(),
                new AuthentificationAnnuaireLdapsAdaptateur.Concurrence(proprietes.liaisonsSimultanees(), proprietes.attenteLiaison())));
    }

    @Bean
    ConclureAuthentificationGestionnaire conclureAuthentificationGestionnaire(ConclureAuthentificationGestionnaire.Donnees donnees,
                                                                              ConclureAuthentificationGestionnaire.Services services) {
        return new ConclureAuthentificationGestionnaire(donnees, services);
    }

    @Bean
    ConclureAuthentificationGestionnaire.Donnees donneesConclusion(PlageReseauRepository plages, SecondFacteurRepository facteurs,
                                                                    DefiSecondFacteurRepository defis) {
        return new ConclureAuthentificationGestionnaire.Donnees(plages, facteurs, defis);
    }

    @Bean
    ConclureAuthentificationGestionnaire.Services servicesConclusion(GenerateurJetonReinitialisation generateur,
                                                                      EmetteurSessionLocale emetteur, ParametresSessionRepository sessions,
                                                                      JournalAcces journal) {
        return new ConclureAuthentificationGestionnaire.Services(generateur, emetteur, sessions, journal, horloge);
    }

    @Bean
    OuvrirSessionAnnuaireGestionnaire ouvrirSessionAnnuaireGestionnaire(OuvrirSessionAnnuaireGestionnaire.Donnees donnees,
                                                                        OuvrirSessionAnnuaireGestionnaire.Services services) {
        return new OuvrirSessionAnnuaireGestionnaire(donnees, services);
    }

    @Bean
    OuvrirSessionAnnuaireGestionnaire.Donnees donneesSessionAnnuaire(ParametresAnnuaireRepository parametres,
                                                                     UtilisateurRepository utilisateurs, CompteAnnuaireRepository comptes,
                                                                     ConfigurationAnnuaire.Reseau reseau) {
        return new OuvrirSessionAnnuaireGestionnaire.Donnees(parametres, utilisateurs, comptes, reseau.correspondances(),
                reseau.attributions());
    }

    /** Correspondances et attributions données par l'annuaire, regroupées pour le câblage. */
    record Reseau(CorrespondanceGroupeRepository correspondances, AttributionAnnuaireRepository attributions) {
    }

    @Bean
    Reseau reseauAnnuaire(CorrespondanceGroupeRepository correspondances, AttributionAnnuaireRepository attributions) {
        return new Reseau(correspondances, attributions);
    }

    @Bean
    OuvrirSessionAnnuaireGestionnaire.Services servicesSessionAnnuaire(AuthentificationAnnuaire annuaire, HachageMotDePasse hachage,
                                                                       ConclureAuthentificationGestionnaire conclusion,
                                                                       JournalAcces journal) {
        return new OuvrirSessionAnnuaireGestionnaire.Services(codes, annuaire, hachage, conclusion, journal,
                new UniteDeTravailIdentiteAdaptateur(transactions), horloge);
    }

    @Bean
    RechercheCompteAnnuaire rechercheCompteAnnuaire(ParametresAnnuaireRepository parametres, UtilisateurRepository utilisateurs,
                                                    CompteAnnuaireRepository comptes) {
        return new RechercheCompteAnnuaire(parametres, utilisateurs, comptes);
    }

    @Bean
    LireModesConnexionGestionnaire lireModesConnexionGestionnaire(ParametresConnexionLocaleRepository locale,
                                                                  ParametresAnnuaireRepository annuaire) {
        return new LireModesConnexionGestionnaire(codes, locale, annuaire);
    }

    @Bean
    LireParametresAnnuaireGestionnaire lireParametresAnnuaireGestionnaire(ParametresAnnuaireRepository parametres,
                                                                          SecretsAnnuaireAdaptateur secrets) {
        return new LireParametresAnnuaireGestionnaire(parametres, secrets);
    }

    @Bean
    ConfigurerAnnuaireGestionnaire configurerAnnuaireGestionnaire(ParametresAnnuaireRepository parametres) {
        return new ConfigurerAnnuaireGestionnaire(parametres, horloge);
    }

    @Bean
    AjouterCorrespondanceGestionnaire ajouterCorrespondanceGestionnaire(CorrespondanceGroupeRepository correspondances, RoleRepository roles,
                                                                        GenerateurIdentifiant identifiants) {
        return new AjouterCorrespondanceGestionnaire(correspondances, roles, identifiants);
    }

    @Bean
    RetirerCorrespondanceGestionnaire retirerCorrespondanceGestionnaire(CorrespondanceGroupeRepository correspondances) {
        return new RetirerCorrespondanceGestionnaire(correspondances);
    }

    @Bean
    AjouterPlageGestionnaire ajouterPlageGestionnaire(PlageReseauRepository plages, GenerateurIdentifiant identifiants) {
        return new AjouterPlageGestionnaire(plages, identifiants);
    }

    @Bean
    RetirerPlageGestionnaire retirerPlageGestionnaire(PlageReseauRepository plages) {
        return new RetirerPlageGestionnaire(plages);
    }

    @Bean
    ListerCorrespondancesGroupeGestionnaire listerCorrespondancesGroupeGestionnaire(AnnuaireLecture lecture) {
        return new ListerCorrespondancesGroupeGestionnaire(lecture);
    }

    @Bean
    ListerPlagesGestionnaire listerPlagesGestionnaire(AnnuaireLecture lecture) {
        return new ListerPlagesGestionnaire(lecture);
    }

    @Bean
    ListerJournalAccesGestionnaire listerJournalAccesGestionnaire(AnnuaireLecture lecture) {
        return new ListerJournalAccesGestionnaire(lecture);
    }

    @Bean
    EmpreinteJournalAcces empreinteJournalAcces() {
        return new EmpreinteJournalAccesAdaptateur(EmpreinteJournalAccesAdaptateur.SHA_256);
    }

    @Bean
    VerifierJournalAccesGestionnaire verifierJournalAccesGestionnaire(ChaineJournalAccesLecture lecture, EmpreinteJournalAcces empreinte) {
        return new VerifierJournalAccesGestionnaire(lecture, empreinte);
    }
}
