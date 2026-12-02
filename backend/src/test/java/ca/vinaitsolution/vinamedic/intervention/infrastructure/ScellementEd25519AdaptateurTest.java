package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesSignatureNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementEd25519Adaptateur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Sceau des notes (ADR 0054) : empreinte SHA-256, sceau Ed25519, rotation par identifiant de clé, clés illisibles refusées. */
class ScellementEd25519AdaptateurTest {

    /** Clé de développement du profil local (non confidentielle). */
    private static final String CLE = "MC4CAQAwBQYDK2VwBCIEIP7EtOVbNzLS8iYjw8ZtmU3eq3XH+iq/FsunAnkjXeQH";
    private static final String FORME = "note\n1\npharmacienne\n2026-06-15T14:00:00Z\nTexte";

    private final ScellementEd25519Adaptateur scellement = ScellementEd25519Adaptateur.depuis(new ProprietesSignatureNotes(CLE, List.of()));

    @Test
    void doitScellerLEmpreinteSha256DeLaFormeCanonique() {
        // Act
        Scelle scelle = scellement.sceller(FORME);

        // Assert
        assertThat(scelle.empreinte()).hasSize(64).isEqualTo(scellement.sceller(FORME).empreinte());
        assertThat(scelle.algorithme()).isEqualTo("Ed25519");
        assertThat(scelle.cle()).isEqualTo(scellement.cleCourante()).hasSize(16);
        assertThat(scellement.estIntegre(FORME, scelle)).isTrue();
    }

    @Test
    void doitDetecterUnContenuAltere() {
        // Arrange
        Scelle scelle = scellement.sceller(FORME);

        // Act
        boolean estIntegre = scellement.estIntegre(FORME + " modifié", scelle);

        // Assert
        assertThat(estIntegre).isFalse();
    }

    @Test
    void doitDetecterUneEmpreinteRecalculeeEtRemplacee() {
        // Arrange
        String altere = FORME + " modifié";
        Scelle original = scellement.sceller(FORME);
        Scelle substitue = new Scelle(scellement.sceller(altere).empreinte(), original.sceau(), original.algorithme(), original.cle());

        // Act
        boolean estIntegre = scellement.estIntegre(altere, substitue);

        // Assert
        assertThat(estIntegre).isFalse();
    }

    @Test
    void doitRefuserUneCleOuUnAlgorithmeInconnus() {
        // Arrange
        Scelle scelle = scellement.sceller(FORME);

        // Act
        boolean cleInconnue = scellement.estIntegre(FORME, new Scelle(scelle.empreinte(), scelle.sceau(), scelle.algorithme(), "ffffffffffffffff"));

        // Assert
        assertThat(cleInconnue).isFalse();
        assertThat(scellement.estIntegre(FORME, new Scelle(scelle.empreinte(), scelle.sceau(), "RSA", scelle.cle()))).isFalse();
        assertThat(scellement.estIntegre(FORME, new Scelle(scelle.empreinte(), "pas du base64 !", scelle.algorithme(), scelle.cle()))).isFalse();
    }

    @Test
    void doitVerifierUneNoteScelleeParUneCleRetiree() {
        // Arrange
        ScellementEd25519Adaptateur ancienne = ScellementEd25519Adaptateur.depuis(new ProprietesSignatureNotes("", List.of()));
        Scelle scelle = ancienne.sceller(FORME);
        ScellementEd25519Adaptateur apresRotation = ScellementEd25519Adaptateur.depuis(new ProprietesSignatureNotes(CLE,
                List.of(ancienne.publiqueCourante(), " ")));

        // Act
        boolean estIntegre = apresRotation.estIntegre(FORME, scelle);

        // Assert
        assertThat(estIntegre).isTrue();
        assertThat(apresRotation.cleCourante()).isNotEqualTo(scelle.cle());
    }

    @Test
    void doitExigerLaCleHorsDeveloppement() {
        // Act & Assert
        assertThatThrownBy(() -> ScellementEd25519Adaptateur.exige(new ProprietesSignatureNotes(" ", null)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("VINAMEDIC_NOTES_CLE_SIGNATURE");
    }

    @Test
    void doitAccepterLaCleExigeeQuandElleEstFournie() {
        // Act
        ScellementEd25519Adaptateur exige = ScellementEd25519Adaptateur.exige(new ProprietesSignatureNotes(CLE, List.of()));

        // Assert
        assertThat(exige.cleCourante()).isEqualTo(scellement.cleCourante());
    }

    @ParameterizedTest
    @ValueSource(strings = {"pas du base64 !", "AAAA", "MC4CAQAwBQYDK2VwBCIEIP7EtOVbNzLS8iYjw8ZtmU3eq3XH+iq/FsunAnkjXeQ="})
    void doitRefuserUneClePriveeIllisible(String cle) {
        // Act & Assert
        assertThatThrownBy(() -> ScellementEd25519Adaptateur.depuis(new ProprietesSignatureNotes(cle, List.of())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void doitRefuserUneClePriveeDUnAutreAlgorithme() {
        // Arrange
        byte[] der = java.util.Base64.getDecoder().decode(CLE);
        der[10] = 0x71;

        // Act & Assert
        assertThatThrownBy(() -> ScellementEd25519Adaptateur.depuis(new ProprietesSignatureNotes(
                java.util.Base64.getEncoder().encodeToString(der), List.of()))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void doitRefuserUneClePubliqueRetireeIllisible() {
        // Act & Assert
        assertThatThrownBy(() -> ScellementEd25519Adaptateur.depuis(new ProprietesSignatureNotes(CLE, List.of("AAAA"))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void doitTaireLaClePriveeDansLesProprietes() {
        // Act
        ProprietesSignatureNotes proprietes = new ProprietesSignatureNotes(CLE, List.of("a", ""));

        // Assert
        assertThat(proprietes.toString()).doesNotContain(CLE).contains("clesRetirees=1");
        assertThat(new ProprietesSignatureNotes(null, null).clePrivee()).isEmpty();
    }
}
