package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Trames MLLP (ST-15 règles 1 et 6) : octets parasites, trames consécutives et fragmentées, 0x1C seul, taille maximale, fin de flux. */
class LecteurTrameMllpTest {

    private static byte[] trame(String message) {
        byte[] contenu = message.getBytes(StandardCharsets.ISO_8859_1);
        byte[] trame = new byte[contenu.length + 3];
        trame[0] = LecteurTrameMllp.DEBUT;
        System.arraycopy(contenu, 0, trame, 1, contenu.length);
        trame[contenu.length + 1] = LecteurTrameMllp.FIN;
        trame[contenu.length + 2] = LecteurTrameMllp.RETOUR;
        return trame;
    }

    private static String texte(LecteurTrameMllp.Lecture lecture) {
        return new String(((LecteurTrameMllp.Trame) lecture).octets(), StandardCharsets.ISO_8859_1);
    }

    @Test
    void doitIgnorerLesOctetsAvantLeDebutDeTrame() throws IOException {
        // Arrange
        byte[] parasites = "bruit\r\n".getBytes(StandardCharsets.ISO_8859_1);
        LecteurTrameMllp lecteur = new LecteurTrameMllp(new SequenceInputStream(new ByteArrayInputStream(parasites),
                new ByteArrayInputStream(trame("MSH|A"))), LecteurTrameMllp.Bornes.taille(1000));

        // Act
        LecteurTrameMllp.Lecture lecture = lecteur.lire();

        // Assert
        assertThat(texte(lecture)).isEqualTo("MSH|A");
    }

    @Test
    void doitLireDesTramesConsecutivesDontUneEnPlusieursMorceaux() throws IOException {
        // Arrange
        byte[] deuxieme = trame("MSH|B");
        InputStream flux = new SequenceInputStream(Collections.enumeration(List.of(new ByteArrayInputStream(trame("MSH|A")),
                new ByteArrayInputStream(deuxieme, 0, 3), new ByteArrayInputStream(deuxieme, 3, deuxieme.length - 3))));
        LecteurTrameMllp lecteur = new LecteurTrameMllp(flux, LecteurTrameMllp.Bornes.taille(1000));
        lecteur.lire();

        // Act
        LecteurTrameMllp.Lecture lecture = lecteur.lire();

        // Assert
        assertThat(texte(lecture)).isEqualTo("MSH|B");
    }

    @Test
    void doitGarderUn0x1CQuiNEstPasSuiviDeRetour() throws IOException {
        // Arrange
        byte[] octets = {LecteurTrameMllp.DEBUT, 'A', LecteurTrameMllp.FIN, 'B', LecteurTrameMllp.FIN, LecteurTrameMllp.RETOUR};
        LecteurTrameMllp lecteur = new LecteurTrameMllp(new ByteArrayInputStream(octets), LecteurTrameMllp.Bornes.taille(1000));

        // Act
        LecteurTrameMllp.Lecture lecture = lecteur.lire();

        // Assert
        assertThat(((LecteurTrameMllp.Trame) lecture).octets()).containsExactly('A', LecteurTrameMllp.FIN, 'B');
    }

    @Test
    void doitSignalerUneTrameTropVolumineuseEnGardantSonDebut() throws IOException {
        // Arrange
        LecteurTrameMllp lecteur = new LecteurTrameMllp(new ByteArrayInputStream(trame("MSH|" + "X".repeat(2000))), LecteurTrameMllp.Bornes.taille(1500));

        // Act
        LecteurTrameMllp.Lecture lecture = lecteur.lire();

        // Assert
        assertThat(lecture).isInstanceOfSatisfying(LecteurTrameMllp.TropVolumineuse.class, trop -> assertThat(new String(trop.debut(),
                StandardCharsets.ISO_8859_1)).startsWith("MSH|XXX").hasSize(LecteurTrameMllp.DEBUT_CONSERVE));
    }

    @Test
    void doitSignalerLaFinDuFluxSansTrame() throws IOException {
        // Arrange
        LecteurTrameMllp lecteur = new LecteurTrameMllp(new ByteArrayInputStream("bruit".getBytes(StandardCharsets.ISO_8859_1)), LecteurTrameMllp.Bornes.taille(1000));

        // Act
        LecteurTrameMllp.Lecture lecture = lecteur.lire();

        // Assert
        assertThat(lecture).isInstanceOf(LecteurTrameMllp.FinDeFlux.class);
    }

    @Test
    void doitPerdreUneTrameInterrompueParLaFinDuFlux() throws IOException {
        // Arrange
        byte[] octets = {LecteurTrameMllp.DEBUT, 'M', 'S', 'H'};
        LecteurTrameMllp lecteur = new LecteurTrameMllp(new ByteArrayInputStream(octets), LecteurTrameMllp.Bornes.taille(1000));

        // Act
        LecteurTrameMllp.Lecture lecture = lecteur.lire();

        // Assert
        assertThat(lecture).isInstanceOf(LecteurTrameMllp.FinDeFlux.class);
    }

    @Test
    void doitSignalerUneTrameTropVolumineuseFaiteDe0x1C() throws IOException {
        // Arrange
        byte[] octets = new byte[5000];
        java.util.Arrays.fill(octets, (byte) LecteurTrameMllp.FIN);
        octets[0] = LecteurTrameMllp.DEBUT;
        LecteurTrameMllp lecteur = new LecteurTrameMllp(new ByteArrayInputStream(octets), LecteurTrameMllp.Bornes.taille(1000));

        // Act
        LecteurTrameMllp.Lecture lecture = lecteur.lire();

        // Assert
        assertThat(lecture).isInstanceOf(LecteurTrameMllp.TropVolumineuse.class);
    }

    @Test
    void doitSignalerUneTrameQuiDepasseSaDureeMaximale() throws IOException {
        // Arrange
        long[] horloge = {0L};
        LecteurTrameMllp.Bornes bornes = new LecteurTrameMllp.Bornes(1000, 100, () -> horloge[0] += 60);
        LecteurTrameMllp lecteur = new LecteurTrameMllp(new ByteArrayInputStream(trame("MSH|LENT")), bornes);

        // Act
        LecteurTrameMllp.Lecture lecture = lecteur.lire();

        // Assert
        assertThat(lecture).isInstanceOf(LecteurTrameMllp.TropVolumineuse.class);
    }
}
