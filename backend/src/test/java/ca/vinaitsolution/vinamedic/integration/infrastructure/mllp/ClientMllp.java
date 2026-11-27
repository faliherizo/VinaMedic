package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** Client MLLP de test (un moteur d'interface) : trames envoyées entières ou en deux écritures TCP, accusés lus un à un. */
final class ClientMllp implements AutoCloseable {

    private static final int DELAI_MS = 5000;
    private final Socket socket;
    private final LecteurTrameMllp lecteur;

    private ClientMllp(Socket socket) {
        this.socket = socket;
        this.lecteur = new LecteurTrameMllp(entree(socket), LecteurTrameMllp.Bornes.taille(Long.MAX_VALUE));
    }

    static ClientMllp ouvrir(int port) {
        try {
            Socket socket = new Socket(InetAddress.getLoopbackAddress(), port);
            socket.setSoTimeout(DELAI_MS);
            return new ClientMllp(socket);
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    /** Connexion TLS, poignée de main comprise : une poignée de main refusée lève une exception. */
    static ClientMllp ouvrirTls(int port, SSLContext contexte) throws IOException {
        SSLSocket socket = (SSLSocket) contexte.getSocketFactory().createSocket(InetAddress.getLoopbackAddress(), port);
        socket.setSoTimeout(DELAI_MS);
        socket.startHandshake();
        return new ClientMllp(socket);
    }

    /** Connexion TLS, envoi du message et lecture de l'accusé ; faux si la poignée de main ou l'échange échoue (aucun accusé). */
    static boolean recoitUnAccuse(int port, SSLContext contexte, String message) {
        try (ClientMllp client = ouvrirTls(port, contexte)) {
            client.envoyer(message);
            return !client.accuse().isEmpty();
        } catch (IOException | UncheckedIOException refusee) {
            return false;
        }
    }

    void envoyer(String message) {
        ecrire(trame(message));
    }

    /** La trame en deux écritures séparées : le serveur la reçoit en plusieurs lectures (règle 1). */
    void envoyerEnDeux(String message) {
        byte[] trame = trame(message);
        int moitie = trame.length / 2;
        ecrire(java.util.Arrays.copyOfRange(trame, 0, moitie));
        pause();
        ecrire(java.util.Arrays.copyOfRange(trame, moitie, trame.length));
    }

    String accuse() {
        try {
            LecteurTrameMllp.Lecture lecture = lecteur.lire();
            return lecture instanceof LecteurTrameMllp.Trame trame ? new String(trame.octets(), StandardCharsets.ISO_8859_1) : "";
        } catch (IOException erreur) {
            return "";
        }
    }

    /** Vrai si le serveur a fermé la connexion (fin de flux ou réinitialisation), sans rien envoyer. */
    boolean estFermeeParLeServeur() {
        try {
            return socket.getInputStream().read() < 0;
        } catch (IOException fermee) {
            return true;
        }
    }

    private static byte[] trame(String message) {
        byte[] contenu = message.getBytes(StandardCharsets.ISO_8859_1);
        byte[] trame = new byte[contenu.length + 3];
        trame[0] = LecteurTrameMllp.DEBUT;
        System.arraycopy(contenu, 0, trame, 1, contenu.length);
        trame[contenu.length + 1] = LecteurTrameMllp.FIN;
        trame[contenu.length + 2] = LecteurTrameMllp.RETOUR;
        return trame;
    }

    private void ecrire(byte[] octets) {
        try {
            OutputStream sortie = socket.getOutputStream();
            sortie.write(octets);
            sortie.flush();
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    private static java.io.InputStream entree(Socket socket) {
        try {
            return socket.getInputStream();
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    private static void pause() {
        try {
            TimeUnit.MILLISECONDS.sleep(50);
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
