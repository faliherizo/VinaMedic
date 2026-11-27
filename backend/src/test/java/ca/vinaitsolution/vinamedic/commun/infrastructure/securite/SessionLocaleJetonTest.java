package ca.vinaitsolution.vinamedic.commun.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.CleSessionLocale;
import ca.vinaitsolution.vinamedic.commun.infrastructure.proprietes.ProprietesSessionLocale;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.jeton.adaptateur.EmetteurSessionLocaleAdaptateur;
import ca.vinaitsolution.vinamedic.support.ChaineDecodageEssai;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Session locale (ADR 0039) : émise RS256 par identite, vérifiée par la chaîne commune, révoquée par la génération du compte. */
class SessionLocaleJetonTest {

    private static final CleSessionLocale CLE = ChaineDecodageEssai.CLE;
    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());

    private static Horloge horloge(Instant instant) {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return instant;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.ofInstant(instant, ZoneOffset.UTC);
            }
        };
    }

    private static DecodeurSessionLocale decodeur(int generationEnVigueur) {
        return new DecodeurSessionLocale(CLE, (tenant, sujet, generation) -> tenant.equals(TENANT) && "jtremblay".equals(sujet)
                && generation == generationEnVigueur);
    }

    private static String jeton(int generation) {
        return new EmetteurSessionLocaleAdaptateur(CLE, horloge(Instant.now())).emettre(TENANT, new SujetUtilisateur("jtremblay"), generation)
                .jeton();
    }

    private static String forger(JWTClaimsSet.Builder revendications) throws JOSEException {
        SignedJWT jeton = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), revendications.issuer(CLE.emetteur()).audience(CLE.audience())
                .expirationTime(Date.from(Instant.now().plus(Duration.ofMinutes(5)))).build());
        jeton.sign(new RSASSASigner(CLE.paire().getPrivate()));
        return jeton.serialize();
    }

    @Test
    void doitAccepterUneSessionDeLaGenerationEnVigueurSansAucunePermission() {
        // Act
        Jwt decode = decodeur(3).decode(jeton(3));

        // Assert
        assertThat(decode.getSubject()).isEqualTo("jtremblay");
        assertThat(decode.getClaimAsString("locataire")).isEqualTo(TENANT.valeur().toString());
        assertThat(decode.getClaimAsString("iss")).isEqualTo("urn:vinamedic:session-locale");
        assertThat(decode.getClaims()).doesNotContainKeys("permissions", "portee");
    }

    @Test
    void doitRefuserUneSessionDUneGenerationPerimee() {
        // Arrange
        String ancienne = jeton(2);

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(ancienne));
    }

    @Test
    void doitRefuserUneSessionExpiree() {
        // Arrange
        String expire = new EmetteurSessionLocaleAdaptateur(CLE, horloge(Instant.now().minus(Duration.ofHours(9))))
                .emettre(TENANT, new SujetUtilisateur("jtremblay"), 3).jeton();

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(expire));
    }

    @Test
    void doitRefuserUneSessionSigneeParUneAutreCle() {
        // Arrange
        String etranger = new EmetteurSessionLocaleAdaptateur(CleSessionLocale.depuis(new ProprietesSessionLocale(null, null, null, null)),
                horloge(Instant.now())).emettre(TENANT, new SujetUtilisateur("jtremblay"), 3).jeton();

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(etranger));
    }

    @ParameterizedTest
    @ValueSource(strings = {"portee", "permissions", "vinamedic_sujet_externe"})
    void doitRefuserUneRevendicationEtrangereAUneSessionLocale(String revendication) throws JOSEException {
        // Arrange
        String forge = forger(new JWTClaimsSet.Builder().subject("jtremblay").claim("locataire", TENANT.valeur().toString())
                .claim("generation", 3).claim(revendication, List.of("x")));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur(3).decode(forge));
    }

    @Test
    void doitRefuserUneSessionSansGeneration() throws JOSEException {
        // Arrange
        String forge = forger(new JWTClaimsSet.Builder().subject("jtremblay").claim("locataire", TENANT.valeur().toString()));

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(forge));
    }

    @Test
    void doitRefuserUneSessionAuTenantIllisible() throws JOSEException {
        // Arrange
        String forge = forger(new JWTClaimsSet.Builder().subject("jtremblay").claim("locataire", "pas-un-uuid").claim("generation", 3));

        // Act & Assert
        assertThatExceptionOfType(JwtException.class).isThrownBy(() -> decodeur(3).decode(forge));
    }

    @Test
    void doitLireUneClePriveeFournieAuFormatPem() {
        // Arrange
        String pem = "-----BEGIN PRIVATE KEY-----\n" + Base64.getMimeEncoder().encodeToString(CLE.paire().getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";

        // Act
        CleSessionLocale lue = CleSessionLocale.depuis(new ProprietesSessionLocale("urn:essai", "api-essai", Duration.ofHours(1), pem));

        // Assert
        assertThat(lue.clePublique()).isEqualTo(CLE.clePublique());
        assertThat(lue.emetteur()).isEqualTo("urn:essai");
        assertThat(lue.audience()).isEqualTo("api-essai");
        assertThat(lue.duree()).isEqualTo(Duration.ofHours(1));
        assertThat(lue.toString()).doesNotContain(pem.substring(40, 80));
    }

    @Test
    void doitRefuserDeDemarrerAvecUneClePriveeIllisible() {
        // Arrange
        ProprietesSessionLocale proprietes = new ProprietesSessionLocale(null, null, null, "-----BEGIN PRIVATE KEY-----\nAAAA\n");

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> CleSessionLocale.depuis(proprietes));
    }

    @Test
    void doitMasquerLaClePriveeDesProprietes() {
        // Act
        String texte = new ProprietesSessionLocale(" ", "", null, "secret-pem").toString();

        // Assert
        assertThat(texte).doesNotContain("secret-pem").contains("urn:vinamedic:session-locale", "vinamedic-api", "PT8H");
    }

    @Test
    void doitAiguillerLaSessionLocaleAvantLesAutresDecodeursPuisExigerUnTenantActif() {
        // Arrange
        ChaineDecodage chaine = new ChaineDecodage(new ca.vinaitsolution.vinamedic.support.RegistreLocatairesFixe(java.util.Set.of(TENANT)),
                decodeur(3));

        // Act
        Jwt decode = chaine.completer(jeton -> {
            throw new BadJwtException("autre décodeur");
        }).decode(jeton(3));

        // Assert
        assertThat(decode.getSubject()).isEqualTo("jtremblay");
    }
}
