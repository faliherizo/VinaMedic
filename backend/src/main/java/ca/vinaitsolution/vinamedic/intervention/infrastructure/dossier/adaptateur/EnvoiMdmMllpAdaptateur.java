package ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.intervention.application.port.EnvoiDossierUsager;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentDeposeVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier.MessageMdm;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier.ReseauxPermis;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesDepotsNotes;

import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Optional;

/**
 * Dépôt HL7 par MLLP (VM-13c, ADR 0060) : l'hôte est résolu puis chaque adresse doit être dans les réseaux permis (sinon aucun octet ne
 * part) ; la connexion vise l'adresse vérifiée (pas de seconde résolution), TLS au choix du tenant avec vérification du nom ; trame
 * MLLP (0x0B … 0x1C 0x0D), accusé lu jusqu'à 64 Ko dans le délai. Aucun échec ne lève : il devient un motif stable du dépôt.
 */
public class EnvoiMdmMllpAdaptateur implements EnvoiDossierUsager {

    private static final int DEBUT = 0x0B;
    private static final int FIN = 0x1C;
    private static final int RETOUR = 0x0D;
    private static final int ACCUSE_MAXIMAL = 64 * 1024;

    private final ProprietesDepotsNotes proprietes;
    private final ReseauxPermis reseaux;
    private final Horloge horloge;
    private final ZoneId fuseau;
    private final SSLSocketFactory tls;

    /** {@code tls} : la fabrique de la JVM (magasin de confiance de l'exploitation) ; en essai, celle d'une AC d'essai. */
    public EnvoiMdmMllpAdaptateur(ProprietesDepotsNotes proprietes, Horloge horloge, ZoneId fuseau, SSLSocketFactory tls) {
        this.proprietes = proprietes;
        this.reseaux = ReseauxPermis.de(proprietes.reseauxPermis());
        this.horloge = horloge;
        this.fuseau = fuseau;
        this.tls = tls;
    }

    /** Avec la fabrique TLS de la JVM (magasin de confiance déclaré par l'exploitation). */
    public static EnvoiMdmMllpAdaptateur parDefaut(ProprietesDepotsNotes proprietes, Horloge horloge, ZoneId fuseau) {
        return new EnvoiMdmMllpAdaptateur(proprietes, horloge, fuseau, (SSLSocketFactory) SSLSocketFactory.getDefault());
    }

    @Override
    public Accuse envoyer(DestinationMllp destination, DocumentDeposeVue document) {
        if (document.pdf().length > proprietes.octetsMaximum()) {
            return Accuse.refuse(DOCUMENT_TROP_VOLUMINEUX);
        }
        Optional<InetAddress> adresse = adressePermise(destination.hote());
        if (adresse.isEmpty()) {
            return Accuse.refuse(DESTINATION_NON_PERMISE);
        }
        String controle = MessageMdm.controle(document);
        byte[] trame = trame(MessageMdm.composer(document, horloge.maintenant(), fuseau));
        try (Socket socket = connecter(adresse.get(), destination)) {
            OutputStream sortie = socket.getOutputStream();
            sortie.write(trame);
            sortie.flush();
            return MessageMdm.lireAccuse(lireAccuse(socket.getInputStream()), controle);
        } catch (SocketTimeoutException delai) {
            return Accuse.refuse(DELAI_DEPASSE);
        } catch (IOException impossible) {
            return Accuse.refuse(CONNEXION_IMPOSSIBLE);
        }
    }

    /** Toutes les adresses de l'hôte doivent être permises (un nom qui en résout une hors plage est refusé en entier). */
    private Optional<InetAddress> adressePermise(String hote) {
        try {
            InetAddress[] adresses = InetAddress.getAllByName(hote);
            return Arrays.stream(adresses).allMatch(reseaux::contient) ? Optional.of(adresses[0]) : Optional.empty();
        } catch (UnknownHostException inconnu) {
            return Optional.empty();
        }
    }

    private Socket connecter(InetAddress adresse, DestinationMllp destination) throws IOException {
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(adresse, destination.port()), (int) proprietes.delaiConnexion().toMillis());
        socket.setSoTimeout((int) proprietes.delaiAccuse().toMillis());
        if (!destination.estTls()) {
            return socket;
        }
        SSLSocket chiffre = (SSLSocket) tls.createSocket(socket, destination.hote(), destination.port(), true);
        SSLParameters parametres = chiffre.getSSLParameters();
        parametres.setEndpointIdentificationAlgorithm("HTTPS");
        chiffre.setSSLParameters(parametres);
        chiffre.startHandshake();
        return chiffre;
    }

    private static byte[] trame(String message) {
        byte[] contenu = message.getBytes(StandardCharsets.UTF_8);
        byte[] trame = new byte[contenu.length + 3];
        trame[0] = DEBUT;
        System.arraycopy(contenu, 0, trame, 1, contenu.length);
        trame[contenu.length + 1] = FIN;
        trame[contenu.length + 2] = RETOUR;
        return trame;
    }

    /** Contenu de la trame d'accusé (sans ses délimiteurs) ; un flux clos ou trop long avant la fin de trame : vide (illisible). */
    private static String lireAccuse(InputStream entree) throws IOException {
        ByteArrayOutputStream accuse = new ByteArrayOutputStream();
        int octet = entree.read();
        while (octet != -1 && octet != FIN && accuse.size() < ACCUSE_MAXIMAL) {
            if (octet != DEBUT) {
                accuse.write(octet);
            }
            octet = entree.read();
        }
        return octet == FIN ? accuse.toString(StandardCharsets.UTF_8) : "";
    }
}
