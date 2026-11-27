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

    /** Compte local d'un sujet : génération en vigueur, utilisateur et connexion locale actifs ou non. */
    record Compte(String sujet, int generation, boolean estUtilisateurActif, boolean estModeActif) {
    }

    /** Utilisateur de ce sujet, avec son compte local, dans ce tenant. */
    void preparer(LocataireId locataire, Compte compte);

    @ParameterizedTest(name = "génération présentée {0}, utilisateur actif {1}, mode actif {2} → {3}")
    @CsvSource({"2, true, true, true", "1, true, true, false", "2, false, true, false", "2, true, false, false"})
    default void doitNAdmettreQueLaGenerationCouranteDUnCompteActif(int presentee, boolean estUtilisateurActif, boolean estModeActif,
                                                                    boolean attendu) {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        String sujet = "s-" + UUID.randomUUID().toString().substring(0, 8);
        preparer(locataire, new Compte(sujet, 2, estUtilisateurActif, estModeActif));

        // Act
        boolean enVigueur = sessions().estEnVigueur(locataire, sujet, presentee);

        // Assert
        assertThat(enVigueur).isEqualTo(attendu);
        assertThat(sessions().estEnVigueur(new LocataireId(UUID.randomUUID()), sujet, 2)).isFalse();
    }
}
