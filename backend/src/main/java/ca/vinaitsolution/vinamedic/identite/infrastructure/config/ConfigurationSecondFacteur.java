package ca.vinaitsolution.vinamedic.identite.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.ConclureAuthentificationGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.ConfirmerEnrolementGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DemarrerEnrolementGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.ReinitialiserSecondFacteurGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.VerifierSecondFacteurGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.port.CalculTotp;
import ca.vinaitsolution.vinamedic.identite.application.port.ChiffrementSecondFacteur;
import ca.vinaitsolution.vinamedic.identite.application.port.GenerateurCodeQr;
import ca.vinaitsolution.vinamedic.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinamedic.identite.application.port.GenerateurSecondFacteur;
import ca.vinaitsolution.vinamedic.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LireSecondFacteurGestionnaire;
import ca.vinaitsolution.vinamedic.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinamedic.identite.infrastructure.aleatoire.adaptateur.GenerateurSecondFacteurAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.cryptographie.adaptateur.CalculTotpAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.cryptographie.adaptateur.ChiffrementSecondFacteurAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.proprietes.ProprietesSecondFacteur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.qr.adaptateur.GenerateurCodeQrAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.transaction.adaptateur.UniteDeTravailIdentiteAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

/** Second facteur TOTP : vérification à la connexion, enrôlement, réinitialisation par l'administrateur (VM-06, ADR 0045). */
@Configuration
public class ConfigurationSecondFacteur {

    private final Horloge horloge;
    private final CodesLocataires codes;
    private final TransactionTemplate transactions;

    public ConfigurationSecondFacteur(Horloge horloge, CodesLocataires codes, TransactionTemplate transactions) {
        this.horloge = horloge;
        this.codes = codes;
        this.transactions = transactions;
    }

    @Bean
    ChiffrementSecondFacteur chiffrementSecondFacteur(ProprietesSecondFacteur proprietes) {
        return new ChiffrementSecondFacteurAdaptateur(proprietes.octets());
    }

    @Bean
    CalculTotp calculTotp() {
        return new CalculTotpAdaptateur(CalculTotpAdaptateur.HMAC_SHA1);
    }

    @Bean
    GenerateurSecondFacteur generateurSecondFacteur() {
        return new GenerateurSecondFacteurAdaptateur(GenerateurSecondFacteurAdaptateur.SHA_256);
    }

    @Bean
    GenerateurCodeQr generateurCodeQr() {
        return new GenerateurCodeQrAdaptateur();
    }

    @Bean
    VerifierSecondFacteurGestionnaire verifierSecondFacteurGestionnaire(VerifierSecondFacteurGestionnaire.Donnees donnees,
                                                                        VerifierSecondFacteurGestionnaire.Cryptographie cryptographie,
                                                                        ConclureAuthentificationGestionnaire conclusion,
                                                                        JournalAcces journal) {
        return new VerifierSecondFacteurGestionnaire(donnees, new VerifierSecondFacteurGestionnaire.Services(codes, cryptographie,
                conclusion, journal, new UniteDeTravailIdentiteAdaptateur(transactions), horloge));
    }

    @Bean
    VerifierSecondFacteurGestionnaire.Donnees donneesVerificationSecondFacteur(DefiSecondFacteurRepository defis,
                                                                               SecondFacteurRepository facteurs,
                                                                               UtilisateurRepository utilisateurs) {
        return new VerifierSecondFacteurGestionnaire.Donnees(defis, facteurs, utilisateurs);
    }

    @Bean
    VerifierSecondFacteurGestionnaire.Cryptographie cryptographieSecondFacteur(GenerateurJetonReinitialisation jetons,
                                                                               GenerateurSecondFacteur secours, CalculTotp totp,
                                                                               ChiffrementSecondFacteur chiffrement) {
        return new VerifierSecondFacteurGestionnaire.Cryptographie(jetons, secours, totp, chiffrement);
    }

    @Bean
    DemarrerEnrolementGestionnaire demarrerEnrolementGestionnaire(UtilisateurRepository utilisateurs, SecondFacteurRepository facteurs,
                                                                  VerifierSecondFacteurGestionnaire.Cryptographie cryptographie,
                                                                  GenerateurCodeQr qr) {
        return new DemarrerEnrolementGestionnaire(utilisateurs, facteurs, new DemarrerEnrolementGestionnaire.Services(
                cryptographie.secours(), cryptographie.chiffrement(), qr));
    }

    @Bean
    ConfirmerEnrolementGestionnaire confirmerEnrolementGestionnaire(UtilisateurRepository utilisateurs, SecondFacteurRepository facteurs,
                                                                    VerifierSecondFacteurGestionnaire.Cryptographie cryptographie,
                                                                    JournalAcces journal) {
        return new ConfirmerEnrolementGestionnaire(utilisateurs, facteurs, new ConfirmerEnrolementGestionnaire.Services(
                cryptographie.secours(), cryptographie.chiffrement(), cryptographie.totp(), journal,
                new UniteDeTravailIdentiteAdaptateur(transactions), horloge));
    }

    @Bean
    ReinitialiserSecondFacteurGestionnaire reinitialiserSecondFacteurGestionnaire(UtilisateurRepository utilisateurs,
                                                                                  SecondFacteurRepository facteurs, JournalAcces journal) {
        return new ReinitialiserSecondFacteurGestionnaire(utilisateurs, facteurs, journal);
    }

    @Bean
    LireSecondFacteurGestionnaire lireSecondFacteurGestionnaire(UtilisateurRepository utilisateurs, SecondFacteurRepository facteurs) {
        return new LireSecondFacteurGestionnaire(utilisateurs, facteurs);
    }
}
