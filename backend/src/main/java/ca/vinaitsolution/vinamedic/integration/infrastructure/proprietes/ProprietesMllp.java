package ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.nio.charset.Charset;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Écouteurs MLLP de l'installation (ST-15 règle 2, ADR 0030) : déclarés par l'exploitant, jamais par un tenant. Aucun écouteur par défaut
 * (réception MLLP désactivée). Une configuration incohérente (port en double, tenant ou connecteur absent, ni TLS ni adresses autorisées,
 * magasin manquant) empêche le démarrage avec un message explicite. Les mots de passe des magasins viennent de l'environnement.
 */
@ConfigurationProperties("vinamedic.integration.mllp")
public record ProprietesMllp(List<Ecouteur> ecouteurs, DataSize tailleMaximale, Duration inactivite, Integer connexionsMaximales,
                             Duration delaiArret, Delais delais) {

    public ProprietesMllp {
        ecouteurs = List.copyOf(Objects.requireNonNullElse(ecouteurs, List.of()));
        tailleMaximale = Objects.requireNonNullElse(tailleMaximale, DataSize.ofMegabytes(1));
        inactivite = Objects.requireNonNullElse(inactivite, Duration.ofMinutes(10));
        connexionsMaximales = Objects.requireNonNullElse(connexionsMaximales, 4);
        delaiArret = Objects.requireNonNullElse(delaiArret, Duration.ofSeconds(10));
        delais = Objects.requireNonNullElse(delais, Delais.PAR_DEFAUT);
        exigerDesPortsDistincts(ecouteurs);
        exigerPositif("taille-maximale", tailleMaximale.toBytes());
        exigerPositif("inactivite", inactivite.toMillis());
        exigerPositif("connexions-maximales", connexionsMaximales);
        exigerPositif("delai-arret", delaiArret.toMillis());
    }

    /** Écouteurs sans autre réglage : valeurs par défaut de l'installation (fabrique : un seul constructeur pour la liaison Spring). */
    public static ProprietesMllp de(List<Ecouteur> ecouteurs) {
        return new ProprietesMllp(ecouteurs, null, null, null, null, null);
    }

    private static void exigerPositif(String propriete, long valeur) {
        if (valeur <= 0) {
            throw new IllegalStateException("vinamedic.integration.mllp." + propriete + " doit être strictement positif");
        }
    }

    /**
     * Délais qui empêchent un client d'occuper une place sans échanger (ST-15 règle 3) : poignée de main TLS et durée totale d'une trame,
     * bien plus courts que l'inactivité entre deux messages.
     */
    public record Delais(Duration poigneeDeMain, Duration trame) {

        public static final Delais PAR_DEFAUT = new Delais(Duration.ofSeconds(10), Duration.ofSeconds(30));

        public Delais {
            poigneeDeMain = Objects.requireNonNullElse(poigneeDeMain, Duration.ofSeconds(10));
            trame = Objects.requireNonNullElse(trame, Duration.ofSeconds(30));
            exigerPositif("delais.poignee-de-main", poigneeDeMain.toMillis());
            exigerPositif("delais.trame", trame.toMillis());
        }
    }

    /** Port 0 : port éphémère choisi par le système (tests), jamais en double. */
    private static void exigerDesPortsDistincts(List<Ecouteur> ecouteurs) {
        Set<Integer> ports = new HashSet<>();
        ecouteurs.stream().map(Ecouteur::port).filter(port -> port != 0).filter(port -> !ports.add(port)).findFirst().ifPresent(port -> {
            throw new IllegalStateException("vinamedic.integration.mllp : le port " + port + " est déclaré par deux écouteurs");
        });
    }

    /** Un écouteur : port, tenant et code du connecteur fixés par l'exploitant, TLS, adresses autorisées (CIDR), jeu de caractères. */
    public record Ecouteur(int port, UUID locataire, String connecteur, Tls tls, List<String> adressesAutorisees, String jeuCaracteres) {

        public Ecouteur {
            if (locataire == null || connecteur == null || connecteur.isBlank()) {
                throw new IllegalStateException("vinamedic.integration.mllp : chaque écouteur exige un tenant et un connecteur (port " + port + ")");
            }
            if (tls == null) {
                throw new IllegalStateException("vinamedic.integration.mllp : l'écouteur " + connecteur + " exige tls.magasin-cles (TLS par défaut)"
                        + " ou tls.actif=false avec des adresses autorisées");
            }
            adressesAutorisees = List.copyOf(Objects.requireNonNullElse(adressesAutorisees, List.of()));
            jeuCaracteres = Optional.ofNullable(jeuCaracteres).filter(valeur -> !valeur.isBlank()).orElse("ISO-8859-1");
            if (!estConnu(jeuCaracteres)) {
                throw new IllegalStateException("vinamedic.integration.mllp : jeu de caractères inconnu « " + jeuCaracteres + " » (" + connecteur + ")");
            }
            if (!tls.actif() && adressesAutorisees.isEmpty()) {
                throw new IllegalStateException("vinamedic.integration.mllp : l'écouteur " + connecteur
                        + " sans TLS exige une liste d'adresses autorisées");
            }
        }
    }

    /** Un nom de jeu illégal (« UTF 8 ») lève une exception au lieu de rendre faux : il est inconnu. */
    static boolean estConnu(String jeu) {
        try {
            return Charset.isSupported(jeu);
        } catch (IllegalArgumentException illegal) {
            return false;
        }
    }

    /** TLS (actif par défaut) : magasin de clés du serveur, magasin de confiance exigé si l'authentification est mutuelle (PKCS12). */
    public record Tls(Boolean actif, String magasinCles, String motDePasseCles, Boolean mutuel, String magasinConfiance,
                      String motDePasseConfiance) {

        public Tls {
            actif = Objects.requireNonNullElse(actif, true);
            mutuel = Objects.requireNonNullElse(mutuel, false);
            if (actif && (magasinCles == null || magasinCles.isBlank())) {
                throw new IllegalStateException("vinamedic.integration.mllp : un écouteur TLS exige tls.magasin-cles");
            }
            if (actif && mutuel && (magasinConfiance == null || magasinConfiance.isBlank())) {
                throw new IllegalStateException("vinamedic.integration.mllp : l'authentification mutuelle exige tls.magasin-confiance");
            }
        }

        @Override
        public String toString() {
            return "Tls[actif=" + actif + ", magasinCles=" + magasinCles + ", motDePasseCles=***, mutuel=" + mutuel + ", magasinConfiance="
                    + magasinConfiance + ", motDePasseConfiance=***]";
        }
    }
}
