package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.vue.EcouteurVue;
import ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes.ProprietesMllp;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Un écouteur MLLP en service (ST-15 règles 3, 9 et 11) : socket d'écoute, admission des connexions (adresses autorisées, plafond de
 * connexions simultanées), un fil virtuel par connexion, métriques par écouteur, arrêt borné. Le tenant et le connecteur sont ceux de la
 * configuration : jamais une donnée du message (ADR 0030).
 */
public final class EcouteMllp {

    private static final Logger JOURNAL = LoggerFactory.getLogger(EcouteMllp.class);
    private static final long ATTENTE_ARRET_MS = 50;
    private static final long ATTENTE_ERREUR_MS = 200;
    private static final long INTERVALLE_AVERTISSEMENT_NS = TimeUnit.MINUTES.toNanos(1);

    private final ProprietesMllp proprietes;
    private final ProprietesMllp.Ecouteur ecouteur;
    private final DependancesMllp dependances;
    private final ServerSocket serveur;
    private final FiltreAdresses filtre;
    private final Semaphore places;
    private final Set<ConnexionMllp> actives = ConcurrentHashMap.newKeySet();
    private final AtomicReference<Instant> dernierMessage = new AtomicReference<>();
    private final AtomicBoolean arretDemande = new AtomicBoolean();
    /** Moment (nanosecondes) du dernier avertissement de refus : un refus répété ne submerge pas le journal. */
    private final AtomicLong dernierAvertissement = new AtomicLong(System.nanoTime() - INTERVALLE_AVERTISSEMENT_NS);

    private EcouteMllp(ProprietesMllp proprietes, ProprietesMllp.Ecouteur ecouteur, DependancesMllp dependances, ServerSocket serveur) {
        this.proprietes = proprietes;
        this.ecouteur = ecouteur;
        this.dependances = dependances;
        this.serveur = serveur;
        this.filtre = FiltreAdresses.de(ecouteur.adressesAutorisees());
        this.places = new Semaphore(proprietes.connexionsMaximales());
        dependances.mesures().gauge("vinamedic.mllp.connexions", Tags.of("connecteur", ecouteur.connecteur()), actives, Set::size);
    }

    /** Ouvre le port de l'écouteur ; un port indisponible ou un magasin illisible empêche le démarrage. */
    public static EcouteMllp ouvrir(ProprietesMllp proprietes, ProprietesMllp.Ecouteur ecouteur, DependancesMllp dependances) {
        try {
            return new EcouteMllp(proprietes, ecouteur, dependances, ContexteTls.ouvrir(ecouteur.port(), ecouteur.tls()));
        } catch (IOException indisponible) {
            throw new IllegalStateException("vinamedic.integration.mllp : port " + ecouteur.port() + " indisponible pour " + ecouteur.connecteur(),
                    indisponible);
        }
    }

    /** Boucle d'acceptation, jusqu'à la fermeture du socket d'écoute ; une erreur persistante (descripteurs épuisés) est espacée. */
    public void accepter() {
        while (!serveur.isClosed()) {
            try {
                admettre(serveur.accept());
            } catch (IOException erreur) {
                signalerErreurDAcceptation(erreur);
            }
        }
    }

    private void signalerErreurDAcceptation(IOException erreur) {
        if (!serveur.isClosed()) {
            JOURNAL.warn("Acceptation MLLP en échec : {}", erreur.getClass().getSimpleName());
            attendre(ATTENTE_ERREUR_MS);
        }
    }

    /** Refus : adresse non autorisée, plafond atteint, ou arrêt demandé (aucune connexion n'échappe à l'arrêt, règle 9). */
    private void admettre(Socket socket) {
        if (arretDemande.get() || !filtre.admet(socket.getInetAddress()) || !places.tryAcquire()) {
            avertirDuRefus(socket);
            Fermeture.silencieuse(socket);
            return;
        }
        ConnexionMllp connexion = new ConnexionMllp(socket, this);
        actives.add(connexion);
        Thread.ofVirtual().name("mllp-" + ecouteur.connecteur()).start(connexion);
    }

    private void avertirDuRefus(Socket socket) {
        long maintenant = System.nanoTime();
        long precedent = dernierAvertissement.get();
        if (maintenant - precedent >= INTERVALLE_AVERTISSEMENT_NS && dernierAvertissement.compareAndSet(precedent, maintenant)) {
            JOURNAL.warn("Connexion MLLP refusée depuis {} (adresse non autorisée, plafond atteint ou arrêt)", socket.getInetAddress().getHostAddress());
        }
    }

    void terminee(ConnexionMllp connexion) {
        actives.remove(connexion);
        places.release();
    }

    void compter(String code) {
        dernierMessage.set(dependances.horloge().maintenant());
        Counter.builder("vinamedic.mllp.messages").tags("connecteur", ecouteur.connecteur(), "accuse", code).register(dependances.mesures())
                .increment();
    }

    /** Cesse d'accepter, laisse finir le message en cours (accusé compris) dans le délai, puis ferme ce qui reste (règle 9). */
    public void arreter() {
        arretDemande.set(true);
        fermerEcoute();
        actives.forEach(ConnexionMllp::arreter);
        long limite = System.nanoTime() + proprietes.delaiArret().toNanos();
        while (!actives.isEmpty() && System.nanoTime() < limite) {
            attendre(ATTENTE_ARRET_MS);
        }
        actives.forEach(ConnexionMllp::fermer);
    }

    private void fermerEcoute() {
        Fermeture.silencieuse(serveur);
    }

    /** Attente courte, non interruptible : l'arrêt reste borné par son délai. */
    private static void attendre(long millisecondes) {
        LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(millisecondes));
    }

    public EcouteurVue vue() {
        return new EcouteurVue(ecouteur.connecteur(), serveur.getLocalPort(), ecouteur.tls().actif(), ecouteur.tls().actif() && ecouteur.tls().mutuel(),
                !serveur.isClosed(), actives.size(), Optional.ofNullable(dernierMessage.get()));
    }

    public boolean estDu(LocataireId locataire) {
        return locataire().equals(locataire);
    }

    LocataireId locataire() {
        return new LocataireId(ecouteur.locataire());
    }

    String connecteur() {
        return ecouteur.connecteur();
    }

    ProprietesMllp proprietes() {
        return proprietes;
    }

    ProprietesMllp.Ecouteur ecouteur() {
        return ecouteur;
    }

    DependancesMllp dependances() {
        return dependances;
    }
}
