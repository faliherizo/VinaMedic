package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes.ProprietesMllp;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Objects;

/**
 * Socket d'écoute d'un écouteur (ST-15 règle 3, B.10.5) : en clair ou TLS 1.2/1.3 avec le magasin de clés (PKCS12) du serveur ;
 * authentification mutuelle exigée si l'écouteur la demande (le magasin de confiance désigne les clients admis).
 */
public final class ContexteTls {

    private static final String[] PROTOCOLES = {"TLSv1.3", "TLSv1.2"};
    private static final int FILE_ATTENTE = 50;

    private ContexteTls() {
    }

    public static ServerSocket ouvrir(int port, ProprietesMllp.Tls tls) throws IOException {
        if (!tls.actif()) {
            return new ServerSocket(port, FILE_ATTENTE);
        }
        SSLServerSocket socket = (SSLServerSocket) contexte(tls).getServerSocketFactory().createServerSocket(port, FILE_ATTENTE);
        socket.setEnabledProtocols(PROTOCOLES);
        socket.setNeedClientAuth(tls.mutuel());
        return socket;
    }

    /** Magasin absent, illisible ou mot de passe erroné : le démarrage échoue en le disant (jamais confondu avec un port indisponible). */
    private static SSLContext contexte(ProprietesMllp.Tls tls) {
        try {
            return initialiser(tls);
        } catch (IOException | GeneralSecurityException erreur) {
            throw new IllegalStateException("vinamedic.integration.mllp : magasin TLS illisible (" + erreur.getClass().getSimpleName() + ")", erreur);
        }
    }

    private static SSLContext initialiser(ProprietesMllp.Tls tls) throws IOException, GeneralSecurityException {
        KeyManagerFactory cles = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        char[] motDePasse = Objects.requireNonNullElse(tls.motDePasseCles(), "").toCharArray();
        cles.init(magasin(tls.magasinCles(), motDePasse), motDePasse);
        TrustManagerFactory confiance = null;
        if (tls.mutuel()) {
            confiance = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            confiance.init(magasin(tls.magasinConfiance(), Objects.requireNonNullElse(tls.motDePasseConfiance(), "").toCharArray()));
        }
        SSLContext contexte = SSLContext.getInstance("TLS");
        contexte.init(cles.getKeyManagers(), confiance == null ? null : confiance.getTrustManagers(), null);
        return contexte;
    }

    private static KeyStore magasin(String chemin, char[] motDePasse) throws IOException, GeneralSecurityException {
        KeyStore magasin = KeyStore.getInstance("PKCS12");
        try (InputStream flux = Files.newInputStream(Path.of(chemin))) {
            magasin.load(flux, motDePasse);
        }
        return magasin;
    }
}
