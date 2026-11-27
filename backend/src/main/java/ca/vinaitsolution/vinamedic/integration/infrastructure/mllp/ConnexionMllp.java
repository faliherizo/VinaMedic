package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import ca.vinaitsolution.vinamedic.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.ReceptionTransportGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.vue.AccuseVue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.net.ssl.SSLSocket;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.Charset;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Une connexion MLLP (ST-15 règles 1, 5 à 8) : poignée de main TLS avant tout échange, messages traités un à un dans l'ordre de réception,
 * accusé envoyé avant la lecture du suivant, inactivité bornée. Le journal ne porte que le code de l'accusé, la durée et MSH-10 haché :
 * jamais le contenu du message.
 */
public final class ConnexionMllp implements Runnable {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ConnexionMllp.class);

    private final Socket socket;
    private final EcouteMllp ecoute;
    private final AtomicBoolean enTraitement = new AtomicBoolean();
    private final AtomicBoolean arretDemande = new AtomicBoolean();

    ConnexionMllp(Socket socket, EcouteMllp ecoute) {
        this.socket = socket;
        this.ecoute = ecoute;
    }

    @Override
    public void run() {
        try (Socket ouverte = socket; ContexteJournal.Portee locataire = ContexteJournal.locataire(ecoute.locataire().valeur().toString());
             ContexteJournal.Portee operation = ContexteJournal.passage("integration.mllp." + ecoute.connecteur())) {
            JOURNAL.info("Connexion MLLP ouverte depuis {}", ouverte.getInetAddress().getHostAddress());
            demarrer(ouverte);
            servir(ouverte);
            JOURNAL.info("Connexion MLLP fermée");
        } catch (IOException fermee) {
            JOURNAL.info("Connexion MLLP fermée : {}", fermee.getClass().getSimpleName());
        } finally {
            ecoute.terminee(this);
        }
    }

    /** Poignée de main TLS bornée par un délai court, puis inactivité entre deux messages (règle 3). */
    private void demarrer(Socket ouverte) throws IOException {
        if (ouverte instanceof SSLSocket chiffree) {
            chiffree.setSoTimeout(Math.toIntExact(ecoute.proprietes().delais().poigneeDeMain().toMillis()));
            chiffree.startHandshake();
        }
        ouverte.setSoTimeout(Math.toIntExact(ecoute.proprietes().inactivite().toMillis()));
    }

    private void servir(Socket ouverte) throws IOException {
        LecteurTrameMllp lecteur = new LecteurTrameMllp(new BufferedInputStream(ouverte.getInputStream()), new LecteurTrameMllp.Bornes(
                ecoute.proprietes().tailleMaximale().toBytes(), ecoute.proprietes().delais().trame().toNanos(), System::nanoTime));
        OutputStream sortie = ouverte.getOutputStream();
        while (!arretDemande.get()) {
            LecteurTrameMllp.Lecture lecture = lecteur.lire();
            enTraitement.set(!(lecture instanceof LecteurTrameMllp.FinDeFlux));
            switch (lecture) {
                case LecteurTrameMllp.Trame trame -> repondre(sortie, trame.octets(), false);
                case LecteurTrameMllp.TropVolumineuse trop -> {
                    repondre(sortie, trop.debut(), true);
                    return;
                }
                case LecteurTrameMllp.FinDeFlux fin -> {
                    return;
                }
            }
        }
    }

    /** Le message lu est déjà marqué « en traitement » : l'arrêt attend son accusé (règle 9). */
    private void repondre(OutputStream sortie, byte[] octets, boolean estTropVolumineuse) throws IOException {
        try {
            Charset jeu = CodageMessage.jeu(octets, Charset.forName(ecoute.ecouteur().jeuCaracteres()));
            AccuseVue accuse = accuser(new String(octets, jeu), estTropVolumineuse);
            sortie.write(LecteurTrameMllp.DEBUT);
            sortie.write(accuse.contenu().getBytes(jeu));
            sortie.write(LecteurTrameMllp.FIN);
            sortie.write(LecteurTrameMllp.RETOUR);
            sortie.flush();
        } finally {
            enTraitement.set(false);
        }
    }

    private AccuseVue accuser(String contenu, boolean estTropVolumineuse) {
        try (ContexteJournal.Portee correlation = ContexteJournal.correlation(ecoute.dependances().generateur().nouveau().toString())) {
            long debut = System.nanoTime();
            AccuseVue accuse = estTropVolumineuse ? rejeter(contenu, ReceptionTransportGestionnaire.TROP_VOLUMINEUX) : recevoir(contenu);
            long duree = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - debut);
            JOURNAL.info("Message MLLP {} en {} ms (MSH-10 haché {})", accuse.code(), duree, EmpreinteControle.SHA_256.de(accuse.controleRecu()));
            ecoute.compter(accuse.code());
            return accuse;
        }
    }

    /**
     * Une erreur technique (base indisponible, transaction annulée) devient un AR : rien n'est appliqué, le moteur renverra. Seule la classe
     * de l'exception est journalisée : son message peut reprendre des valeurs du message (détail du serveur de base de données, règle 8).
     */
    private AccuseVue recevoir(String contenu) {
        try {
            return ecoute.dependances().reception().traiter(new RecevoirMessageCommande(ecoute.locataire(), ecoute.connecteur(), contenu));
        } catch (RuntimeException technique) {
            JOURNAL.error("Réception MLLP en échec technique : {}", technique.getClass().getName());
            return rejeter(contenu, ReceptionTransportGestionnaire.ERREUR_TECHNIQUE);
        }
    }

    private AccuseVue rejeter(String contenu, String motif) {
        return ecoute.dependances().reception().rejeter(contenu, motif);
    }

    /** Arrêt (règle 9) : une connexion au repos est fermée tout de suite ; celle qui traite un message ferme après son accusé. */
    void arreter() {
        arretDemande.set(true);
        if (!enTraitement.get()) {
            fermer();
        }
    }

    void fermer() {
        Fermeture.silencieuse(socket);
    }
}
