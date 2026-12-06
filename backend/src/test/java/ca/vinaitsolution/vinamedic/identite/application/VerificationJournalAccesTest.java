package ca.vinaitsolution.vinamedic.identite.application;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.ChaineJournalAccesLecture;
import ca.vinaitsolution.vinamedic.identite.application.port.EmpreinteJournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.requete.VerifierJournalAccesRequete;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.VerifierJournalAccesGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.vue.VerificationJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinamedic.identite.doublure.JournalAccesChaineMemoire;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Vérification du journal des accès (EF-34, VM-21) : par tranches, maillon retiré, maillons comptés ; l'instantané
 * qui écarte une rétention concurrente est prouvé sur PostgreSQL ({@code JournalAccesChaineAdaptateurTest}). */
class VerificationJournalAccesTest {

    private static final EmpreinteJournalAcces EMPREINTE = texte -> Integer.toHexString(texte.hashCode());
    private static final int TRANCHE = ChaineJournalAccesLecture.TAILLE_TRANCHE;
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private final JournalAccesChaineMemoire journal = new JournalAccesChaineMemoire(EMPREINTE);

    private void consigner(int nombre) {
        LongStream.range(0, nombre).forEach(rang -> journal.consigner(new EvenementAcces(LOCATAIRE, EvenementAcces.Nature.DECONNEXION,
                Optional.empty(), Optional.empty(), Optional.empty(), "n" + rang)));
    }

    private VerificationJournalAccesVue verifier(ChaineJournalAccesLecture lecture) {
        return new VerifierJournalAccesGestionnaire(lecture, EMPREINTE).traiter(new VerifierJournalAccesRequete(LOCATAIRE));
    }

    @Test
    void doitVerifierUneChaineDePlusieursTranches() {
        // Arrange
        consigner(TRANCHE * 2 + 5);

        // Act
        VerificationJournalAccesVue resultat = verifier(journal);

        // Assert
        assertThat(resultat).isEqualTo(new VerificationJournalAccesVue(true, TRANCHE * 2 + 5L, Optional.empty()));
    }

    @Test
    void doitNommerLeMaillonRetireSurUneTrancheSuivanteEtCompterLesMaillonsVerifies() {
        // Arrange
        consigner(TRANCHE + 10);
        journal.retirer(LOCATAIRE, TRANCHE + 3L);

        // Act
        VerificationJournalAccesVue resultat = verifier(journal);

        // Assert
        assertThat(resultat).isEqualTo(new VerificationJournalAccesVue(false, TRANCHE + 2L, Optional.of(TRANCHE + 3L)));
    }

    @Test
    void doitDeclarerIntegreUnJournalSansMaillon() {
        // Act
        VerificationJournalAccesVue resultat = verifier(journal);

        // Assert
        assertThat(resultat).isEqualTo(new VerificationJournalAccesVue(true, 0, Optional.empty()));
    }
}
