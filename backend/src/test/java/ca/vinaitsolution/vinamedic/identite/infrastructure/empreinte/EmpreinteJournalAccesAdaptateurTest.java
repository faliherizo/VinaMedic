package ca.vinaitsolution.vinamedic.identite.infrastructure.empreinte;

import ca.vinaitsolution.vinamedic.identite.infrastructure.empreinte.adaptateur.EmpreinteJournalAccesAdaptateur;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Empreinte SHA-256 du journal des accès (EF-34, VM-21) : vecteur connu, texte UTF-8, algorithme absent refusé. */
class EmpreinteJournalAccesAdaptateurTest {

    private final EmpreinteJournalAccesAdaptateur sha256 = new EmpreinteJournalAccesAdaptateur(EmpreinteJournalAccesAdaptateur.SHA_256);

    @Test
    void doitRendreLeVecteurConnuDeSha256() {
        // Act
        String empreinte = sha256.empreinte("abc");

        // Assert
        assertThat(empreinte).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void doitEmpreindreLeTexteEnUtf8() {
        // Act
        String empreinte = sha256.empreinte("\u00e9");

        // Assert
        assertThat(empreinte).isEqualTo("4a99557e4033c3539de2eb65472017cad5f9557f7a0625a09f1c3f6e2ba69c4c");
    }

    @Test
    void doitRefuserUnAlgorithmeIndisponible() {
        // Arrange
        EmpreinteJournalAccesAdaptateur inconnu = new EmpreinteJournalAccesAdaptateur("SHA-0");

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> inconnu.empreinte("abc")).withMessageContaining("SHA-0");
    }
}
