package ca.vinaitsolution.vinamedic.identite.infrastructure.annuaire.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.CapaciteDepassee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinamedic.identite.application.vue.PersonneAnnuaireVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinamedic.identite.domaine.exception.AnnuaireIndisponible;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UrlAnnuaire;
import com.unboundid.ldap.sdk.Filter;
import com.unboundid.ldap.sdk.LDAPConnection;
import com.unboundid.ldap.sdk.LDAPConnectionOptions;
import com.unboundid.ldap.sdk.LDAPException;
import com.unboundid.ldap.sdk.LDAPSearchException;
import com.unboundid.ldap.sdk.ResultCode;
import com.unboundid.ldap.sdk.SearchRequest;
import com.unboundid.ldap.sdk.SearchResult;
import com.unboundid.ldap.sdk.SearchResultEntry;
import com.unboundid.ldap.sdk.SearchScope;
import com.unboundid.util.ssl.HostNameSSLSocketVerifier;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Liaison LDAPS à l'Active Directory de l'organisme (DV-4.3, ADR 0045), par UnboundID LDAP SDK.
 * <ul>
 *   <li>TLS seulement ({@code ldaps://}, jamais StartTLS) ; confiance = l'AC de l'organisme et elle seule ; nom d'hôte vérifié ;</li>
 *   <li>hôte résolu et confronté aux réseaux permis par l'exploitation (SSRF) ; délais de connexion et de réponse bornés ; aucune
 *   référence suivie ;</li>
 *   <li>recherche par le compte de service avec un filtre construit par l'API ({@link Filter#createEqualityFilter}, échappement
 *   RFC 4515), 2 résultats au plus (ambigu = refus) ; liaison au DN trouvé avec le mot de passe de la personne, sur une connexion à
 *   part ; groupes {@code (member=<DN>)} sous la base des groupes, {@value #GROUPES_MAXIMUM} au plus ;</li>
 *   <li>liaisons simultanées bornées par un sémaphore, comme Argon2id (API4:2023).</li>
 * </ul>
 * Mot de passe refusé, identifiant inconnu ou ambigu : rien. Toute autre erreur (réseau, TLS, compte de service, secret absent) :
 * {@link AnnuaireIndisponible}, sans détail (ni secret, ni DN, ni identifiant dans l'exception).
 */
public class AuthentificationAnnuaireLdapsAdaptateur implements AuthentificationAnnuaire {

    static final int GROUPES_MAXIMUM = 500;
    static final String SATURE = "identite.connexion.capacite-depassee";
    private static final int RESULTATS_MAXIMUM = 2;
    private static final String AUCUN_ATTRIBUT = "1.1";
    private static final String MEMBRE = "member";

    private final SecretsAnnuaireAdaptateur secrets;
    private final Reglages reglages;
    private final Semaphore permis;

    /** Réseaux où un annuaire peut se trouver, délais et liaisons simultanées. */
    public record Reglages(List<PlageReseau> reseauxPermis, Duration delaiConnexion, Duration delaiReponse, Concurrence concurrence) {

        public Reglages {
            reseauxPermis = List.copyOf(reseauxPermis);
            Objects.requireNonNull(delaiConnexion, "delaiConnexion");
            Objects.requireNonNull(delaiReponse, "delaiReponse");
            Objects.requireNonNull(concurrence, "concurrence");
        }
    }

    /** Liaisons simultanées par instance et attente d'un permis. */
    public record Concurrence(int liaisonsSimultanees, Duration attente) {
    }

    public AuthentificationAnnuaireLdapsAdaptateur(SecretsAnnuaireAdaptateur secrets, Reglages reglages) {
        this.secrets = Objects.requireNonNull(secrets, "secrets");
        this.reglages = Objects.requireNonNull(reglages, "reglages");
        this.permis = new Semaphore(reglages.concurrence().liaisonsSimultanees());
    }

    @Override
    public Optional<PersonneAnnuaireVue> authentifier(LocataireId locataire, ParametresAnnuaire.Configuration configuration,
                                                      SujetUtilisateur identifiant, MotDePasse motDePasse) {
        String secret = secrets.secret(locataire).orElseThrow(AnnuaireIndisponible::new);
        if (!acquerir()) {
            throw new CapaciteDepassee(SATURE, Duration.ofSeconds(1));
        }
        try {
            return lier(configuration, secret, identifiant, motDePasse);
        } catch (LDAPException | GeneralSecurityException | IOException panne) {
            throw new AnnuaireIndisponible();
        } finally {
            permis.release();
        }
    }

    private Optional<PersonneAnnuaireVue> lier(ParametresAnnuaire.Configuration configuration, String secret, SujetUtilisateur identifiant,
                                               MotDePasse motDePasse) throws LDAPException, GeneralSecurityException, IOException {
        SSLSocketFactory tls = tls(configuration.autorite().certificats());
        try (LDAPConnection service = connecter(configuration.url(), tls)) {
            service.bind(configuration.compteService().valeur(), secret);
            Optional<String> nom = chercher(service, configuration.recherche(), identifiant);
            Optional<NomDistinctif> lu = nom.flatMap(AuthentificationAnnuaireLdapsAdaptateur::lire);
            if (lu.isEmpty() || !verifier(configuration.url(), tls, nom.get(), motDePasse)) {
                return Optional.empty();
            }
            return Optional.of(new PersonneAnnuaireVue(lu.get(), groupes(service, configuration.recherche(), nom.get())));
        }
    }

    private Optional<String> chercher(LDAPConnection service, ParametresAnnuaire.Recherche recherche, SujetUtilisateur identifiant)
            throws LDAPException {
        Filter filtre = Filter.createANDFilter(Filter.createPresenceFilter("objectClass"),
                Filter.createEqualityFilter(recherche.attributIdentifiant().valeur(), identifiant.valeur()));
        SearchRequest demande = new SearchRequest(recherche.basePersonnes().valeur(), SearchScope.SUB, filtre, AUCUN_ATTRIBUT);
        demande.setSizeLimit(RESULTATS_MAXIMUM);
        demande.setTimeLimitSeconds(Math.toIntExact(Math.max(1, reglages.delaiReponse().toSeconds())));
        try {
            SearchResult resultat = service.search(demande);
            return resultat.getEntryCount() == 1 ? Optional.of(resultat.getSearchEntries().getFirst().getDN()) : Optional.empty();
        } catch (LDAPSearchException trop) {
            if (trop.getResultCode() == ResultCode.SIZE_LIMIT_EXCEEDED) {
                return Optional.empty();
            }
            throw trop;
        }
    }

    /** Liaison au nom de la personne, sur une connexion à part : le compte de service garde la sienne. */
    private boolean verifier(UrlAnnuaire url, SSLSocketFactory tls, String nom, MotDePasse motDePasse)
            throws LDAPException, IOException {
        try (LDAPConnection personne = connecter(url, tls)) {
            personne.bind(nom, motDePasse.reveler());
            return true;
        } catch (LDAPException refus) {
            if (refus.getResultCode() == ResultCode.INVALID_CREDENTIALS) {
                return false;
            }
            throw refus;
        }
    }

    private Set<NomDistinctif> groupes(LDAPConnection service, ParametresAnnuaire.Recherche recherche, String nom) throws LDAPException {
        SearchRequest demande = new SearchRequest(recherche.baseGroupes().valeur(), SearchScope.SUB,
                Filter.createEqualityFilter(MEMBRE, nom), AUCUN_ATTRIBUT);
        demande.setSizeLimit(GROUPES_MAXIMUM);
        return service.search(demande).getSearchEntries().stream().map(SearchResultEntry::getDN)
                .map(AuthentificationAnnuaireLdapsAdaptateur::lire).flatMap(Optional::stream).collect(Collectors.toUnmodifiableSet());
    }

    /** Nom rendu par l'annuaire, s'il a une forme que la plateforme sait comparer ; sinon écarté. */
    static Optional<NomDistinctif> lire(String nom) {
        try {
            return Optional.of(new NomDistinctif(nom));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }

    private LDAPConnection connecter(UrlAnnuaire url, SSLSocketFactory tls) throws LDAPException, IOException {
        verifierReseau(url.hote());
        LDAPConnectionOptions options = new LDAPConnectionOptions();
        options.setConnectTimeoutMillis(Math.toIntExact(reglages.delaiConnexion().toMillis()));
        options.setResponseTimeoutMillis(reglages.delaiReponse().toMillis());
        options.setFollowReferrals(false);
        options.setSSLSocketVerifier(new HostNameSSLSocketVerifier(true));
        return new LDAPConnection(tls, options, url.hote(), url.port());
    }

    /** Chaque adresse de l'hôte doit appartenir à un réseau permis par l'exploitation (SSRF, ADR 0045). */
    private void verifierReseau(String hote) throws UnknownHostException {
        List<AdresseReseau> adresses = Arrays.stream(InetAddress.getAllByName(hote)).map(InetAddress::getHostAddress)
                .map(AdresseReseau::lire).flatMap(Optional::stream).toList();
        boolean estPermis = !adresses.isEmpty() && adresses.stream()
                .allMatch(adresse -> reglages.reseauxPermis().stream().anyMatch(reseau -> reseau.contient(adresse)));
        if (!estPermis) {
            throw new UnknownHostException("hôte d'annuaire hors des réseaux permis");
        }
    }

    /** Confiance limitée aux certificats de l'AC de l'organisme : jamais le magasin de la JVM. */
    static SSLSocketFactory tls(List<X509Certificate> autorites) throws GeneralSecurityException, IOException {
        KeyStore magasin = KeyStore.getInstance(KeyStore.getDefaultType());
        magasin.load(null, null);
        for (int rang = 0; rang < autorites.size(); rang++) {
            magasin.setCertificateEntry("ac-" + rang, autorites.get(rang));
        }
        TrustManagerFactory confiance = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        confiance.init(magasin);
        SSLContext contexte = SSLContext.getInstance("TLS");
        contexte.init(null, confiance.getTrustManagers(), new SecureRandom());
        return contexte.getSocketFactory();
    }

    private boolean acquerir() {
        try {
            return permis.tryAcquire(reglages.concurrence().attente().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
