package ca.vinaitsolution.vinamedic.rapport.infrastructure.export;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;

/** Octets d'un fichier exporté, écrits en mémoire ; une erreur d'écriture devient une {@link UncheckedIOException} (500). */
public final class EcritureFichier {

    /** Ce qui écrit le fichier dans le flux reçu. */
    @FunctionalInterface
    public interface Ecriture {

        void ecrire(OutputStream sortie) throws IOException;
    }

    private EcritureFichier() {
    }

    public static byte[] octets(Ecriture ecriture) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        try {
            ecriture.ecrire(sortie);
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
        return sortie.toByteArray();
    }
}
