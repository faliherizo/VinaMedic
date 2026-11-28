package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des sessions locales en vigueur (ADR 0039), exécuté contre la doublure et contre PostgreSQL (LSP) : seule la génération
 * courante d'un compte d'utilisateur actif, dans un tenant dont la connexion locale est active, ouvre une session.
 */
public interface SessionsLocalesContrat {

    SessionsLocales sessions();

    /** Compte d'un sujet pour une méthode ({@code locale} ou {@code annuaire}) : génération, utilisateur et mode actifs ou non. */
    record Compte(String sujet, String methode, int generation, Etats etats) {
    }

    /** Utilisateur actif, mode (connexion locale ou annuaire) actif dans le tenant. */
    record Etats(boolean estUtilisateurActif, boolean estModeActif) {
    }

    /** Utilisateur de ce sujet, avec son compte local, dans ce tenant. */
    void preparer(LocataireId locataire, Compte compte);

    @ParameterizedTest(name = "{0} : génération présentée {1}, utilisateur actif {2}, mode actif {3} → {4}")
    @CsvSource({"locale, 2, true, true, true", "locale, 1, true, true, false", "locale, 2, false, true, false",
            "locale, 2, true, false, false", "annuaire, 2, true, true, true", "annuaire, 1, true, true, false",
            "annuaire, 2, false, true, false", "annuaire, 2, true, false, false"})
    default void doitNAdmettreQueLaGenerationCouranteDUnCompteActif(String methode, int presentee, boolean estUtilisateurActif,
                                                                    boolean estModeActif, boolean attendu) {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        String sujet = "s-" + UUID.randomUUID().toString().substring(0, 8);
        preparer(locataire, new Compte(sujet, methode, 2, new Etats(estUtilisateurActif, estModeActif)));

        // Act
        boolean enVigueur = sessions().estEnVigueur(locataire, sujet, methode, presentee);

        // Assert
        assertThat(enVigueur).isEqualTo(attendu);
        assertThat(sessions().estEnVigueur(new LocataireId(UUID.randomUUID()), sujet, methode, 2)).isFalse();
        assertThat(sessions().estEnVigueur(locataire, sujet, "locale".equals(methode) ? "annuaire" : "locale", 2)).isFalse();
        assertThat(sessions().estEnVigueur(locataire, sujet, "inconnue", 2)).isFalse();
    }
}
