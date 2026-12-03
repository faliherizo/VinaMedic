package ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ApplicationVinaSignVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.VinaSignIndisponible;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.VinaSignNonConfigure;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.doublure.NotesMemoire;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.adaptateur.CachetPdfAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesVinaSign;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.MagasinCertificats;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.adaptateur.ScellementVinaSignAdaptateur;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Cachet VinaSign (VM-13e, ADR 0062) contre une doublure HTTP conforme au contrôleur de VinaSign : jeton {@code private_key_jwt} gardé
 * jusqu'à son échéance, seule l'empreinte part, CMS vérifié avant d'être retenu (R-12) puis vérifié hors ligne par les ancres (R-13) ;
 * toute panne ou réponse non conforme est un refus temporaire (R-11) ; PDF PAdES cacheté sur la plage {@code ByteRange} ; coffre
 * illisible : démarrage refusé.
 */
class VinaSignTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final LocataireId LOCATAIRE = new LocataireId(TENANT);
    private static final LocataireId SANS_APPLICATION = new LocataireId(UUID.randomUUID());
    private static final String FORME = "note|1|pharmacienne|2026-12-03T15:00:00Z|Texte";

    private static VinaSignEssai vinaSign;
    private static VinaSignEssai autreVinaSign;
    private static byte[] pdf;

    private final NotesMemoire parametres = new NotesMemoire();

    @BeforeAll
    static void demarrer() throws IOException {
        vinaSign = VinaSignEssai.demarrer();
        autreVinaSign = VinaSignEssai.demarrer();
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            document.save(sortie);
            pdf = sortie.toByteArray();
        }
    }

    @AfterAll
    static void arreter() {
        vinaSign.close();
        autreVinaSign.close();
    }

    @AfterEach
    void retablir() {
        vinaSign.mode(VinaSignEssai.Mode.NORMAL);
    }

    private static RegistreVinaSign registre(String serveur) {
        return RegistreVinaSign.lire(new ProprietesVinaSign(serveur, "", vinaSign.applications(TENANT), vinaSign.ancres(), null), false);
    }

    private static ClientVinaSign client(RegistreVinaSign registre) {
        RestClient http = RestClient.create();
        return new ClientVinaSign(registre, new JetonsVinaSign(registre, http, new HorlogeReglable(Instant.now()), UUID::randomUUID),
                new VerificateurCmsVinaSign(registre.ancres()), http);
    }

    private static ScellementVinaSignAdaptateur cachet() {
        RegistreVinaSign registre = registre(vinaSign.serveur());
        return new ScellementVinaSignAdaptateur(registre, client(registre), new VerificateurCmsVinaSign(registre.ancres()));
    }

    private CachetPdfAdaptateur cachetPdf() {
        parametres.enregistrer(LOCATAIRE, ParametresNotes.AUCUN.avecSignature(StrategieSignature.VINASIGN));
        RegistreVinaSign registre = registre(vinaSign.serveur());
        return new CachetPdfAdaptateur(List.of(new SignataireCmsVinaSign(registre, client(registre))), parametres,
                new HorlogeReglable(Instant.now()));
    }

    /** Une signature tentée pendant une panne de VinaSign (refusée), puis VinaSign rétabli. */
    private static void scellerEnPanne(ScellementVinaSignAdaptateur cachet) {
        vinaSign.mode(VinaSignEssai.Mode.PANNE);
        try {
            cachet.sceller(LOCATAIRE, FORME);
        } catch (VinaSignIndisponible attendue) {
            vinaSign.mode(VinaSignEssai.Mode.NORMAL);
        }
    }

    /** Signataire du CMS inclus dans le PDF, vérifié sur le contenu couvert par la plage ByteRange. */
    private static SignerInformation signataireDuPdf(byte[] cachete) throws Exception {
        try (PDDocument document = Loader.loadPDF(cachete)) {
            PDSignature signature = document.getLastSignatureDictionary();
            CMSSignedData cms = new CMSSignedData(new CMSProcessableByteArray(signature.getSignedContent(cachete)),
                    new org.bouncycastle.asn1.ASN1InputStream(signature.getContents()).readObject().getEncoded());
            return cms.getSignerInfos().getSigners().iterator().next();
        }
    }

    @Test
    void doitScellerParLeCachetVinaSignEtVerifierSansAppelerVinaSign() {
        // Arrange
        ScellementVinaSignAdaptateur cachet = cachet();
        Scelle scelle = cachet.sceller(LOCATAIRE, FORME);
        vinaSign.mode(VinaSignEssai.Mode.PANNE);

        // Act
        boolean estIntegre = cachet.estIntegre(LOCATAIRE, FORME, scelle);

        // Assert
        assertThat(estIntegre).isTrue();
        assertThat(scelle.algorithme()).isEqualTo(ScellementVinaSignAdaptateur.ALGORITHME);
        assertThat(cachet.reconnait(scelle)).isTrue();
        assertThat(scelle.cle()).isEqualTo(MagasinCertificats.identifiant(encode(vinaSign.cachet())));
        assertThat(scelle.empreinte()).hasSize(64);
    }

    @Test
    void doitGarderLHorodatageRendusParVinaSignDansLeScelle() throws Exception {
        // Act
        Scelle scelle = cachet().sceller(LOCATAIRE, FORME);

        // Assert
        SignerInformation signataire = new CMSSignedData(Base64.getDecoder().decode(scelle.sceau())).getSignerInfos().getSigners()
                .iterator().next();
        assertThat(signataire.getUnsignedAttributes().get(PKCSObjectIdentifiers.id_aa_signatureTimeStampToken)).isNotNull();
    }

    @Test
    void doitDetecterUneAlterationOuUnScelleFalsifie() {
        // Arrange
        ScellementVinaSignAdaptateur cachet = cachet();
        Scelle scelle = cachet.sceller(LOCATAIRE, FORME);

        // Act
        boolean modifie = cachet.estIntegre(LOCATAIRE, FORME + " modifié", scelle);

        // Assert
        assertThat(modifie).isFalse();
        assertThat(cachet.estIntegre(LOCATAIRE, FORME, new Scelle(scelle.empreinte(), "pas du base64 !", scelle.algorithme(),
                scelle.cle()))).isFalse();
        assertThat(cachet.estIntegre(LOCATAIRE, FORME, new Scelle(scelle.empreinte(), "AAAA", scelle.algorithme(), scelle.cle())))
                .isFalse();
        assertThat(cachet.estIntegre(LOCATAIRE, FORME, new Scelle(scelle.empreinte(), scelle.sceau(), scelle.algorithme(),
                "0123456789abcdef0123456789abcdef"))).isFalse();
    }

    @Test
    void doitRefuserUnCmsDUnCachetQuiNEstPasUneAncreALaVerification() {
        // Arrange
        ScellementVinaSignAdaptateur cachet = cachet();
        Scelle scelle = cachet.sceller(LOCATAIRE, FORME);
        RegistreVinaSign autresAncres = RegistreVinaSign.lire(new ProprietesVinaSign("", "", "", VinaSignEssai.pem(
                autreVinaSign.cachet()), null), false);
        ScellementVinaSignAdaptateur autreConfiance = new ScellementVinaSignAdaptateur(autresAncres, client(autresAncres),
                new VerificateurCmsVinaSign(autresAncres.ancres()));

        // Act
        boolean estIntegre = autreConfiance.estIntegre(LOCATAIRE, FORME, scelle);

        // Assert
        assertThat(estIntegre).isFalse();
    }

    @Test
    void doitGarderLeJetonJusquASonEcheance() {
        // Arrange
        ScellementVinaSignAdaptateur cachet = cachet();
        int jetonsAvant = vinaSign.jetonsEmis();
        cachet.sceller(LOCATAIRE, FORME);

        // Act
        cachet.sceller(LOCATAIRE, FORME + " suite");

        // Assert
        assertThat(vinaSign.jetonsEmis() - jetonsAvant).isEqualTo(1);
    }

    @Test
    void doitRedemanderUnJetonApresUnRefusTemporaire() {
        // Arrange
        ScellementVinaSignAdaptateur cachet = cachet();
        cachet.sceller(LOCATAIRE, FORME);
        scellerEnPanne(cachet);
        int jetonsAvant = vinaSign.jetonsEmis();

        // Act
        cachet.sceller(LOCATAIRE, FORME);

        // Assert
        assertThat(vinaSign.jetonsEmis() - jetonsAvant).isEqualTo(1);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = VinaSignEssai.Mode.class, names = "NORMAL", mode = EnumSource.Mode.EXCLUDE)
    void doitRefuserTemporairementToutePanneOuReponseNonConforme(VinaSignEssai.Mode panne) {
        // Arrange
        ScellementVinaSignAdaptateur cachet = cachet();
        vinaSign.mode(panne);

        // Act & Assert
        assertThatThrownBy(() -> cachet.sceller(LOCATAIRE, FORME)).isInstanceOf(VinaSignIndisponible.class)
                .hasMessage(VinaSignIndisponible.CODE);
    }

    @Test
    void doitRefuserTemporairementUnVinaSignInjoignable() {
        // Arrange
        RegistreVinaSign injoignable = registre("http://127.0.0.1:9");
        ScellementVinaSignAdaptateur cachet = new ScellementVinaSignAdaptateur(injoignable, client(injoignable),
                new VerificateurCmsVinaSign(injoignable.ancres()));

        // Act & Assert
        assertThatThrownBy(() -> cachet.sceller(LOCATAIRE, FORME)).isInstanceOf(VinaSignIndisponible.class);
    }

    @Test
    void doitRefuserUnTenantSansApplicationDeclaree() {
        // Arrange
        ScellementVinaSignAdaptateur cachet = cachet();

        // Act & Assert
        assertThatThrownBy(() -> cachet.exigerDisponible(SANS_APPLICATION)).isInstanceOf(VinaSignNonConfigure.class)
                .hasMessage(VinaSignNonConfigure.CODE);
    }

    @Test
    void doitDecrireLApplicationDuTenantSansSaCle() {
        // Arrange
        ScellementVinaSignAdaptateur cachet = cachet();

        // Act
        cachet.exigerDisponible(LOCATAIRE);

        // Assert
        assertThat(cachet.application(LOCATAIRE)).contains(new ApplicationVinaSignVue(vinaSign.serveur(), VinaSignEssai.CLIENT));
        assertThat(cachet.application(SANS_APPLICATION)).isEmpty();
        assertThat(cachet.strategie()).isEqualTo(StrategieSignature.VINASIGN);
        assertThatThrownBy(() -> cachet.sceller(SANS_APPLICATION, FORME)).isInstanceOf(VinaSignNonConfigure.class);
    }

    @Test
    void doitApposerUnCachetPadesHorodateSurLaPlageDuPdf() throws Exception {
        // Act
        byte[] cachete = cachetPdf().apposer(LOCATAIRE, pdf);

        // Assert
        SignerInformation signataire = signataireDuPdf(cachete);
        assertThat(cachete).startsWith(pdf);
        assertThat(signataire.verify(new JcaSimpleSignerInfoVerifierBuilder().build(vinaSign.cachet()))).isTrue();
        assertThat(signataire.getUnsignedAttributes().get(PKCSObjectIdentifiers.id_aa_signatureTimeStampToken)).isNotNull();
    }

    @Test
    void doitRendreLePdfTelQuelPourUnTenantSansApplication() {
        // Arrange
        CachetPdfAdaptateur cachet = cachetPdf();
        parametres.enregistrer(SANS_APPLICATION, ParametresNotes.AUCUN.avecSignature(StrategieSignature.VINASIGN));

        // Act
        byte[] rendu = cachet.apposer(SANS_APPLICATION, pdf);

        // Assert
        assertThat(rendu).isSameAs(pdf);
    }

    @Test
    void doitRefuserTemporairementLeCachetDuPdfQuandVinaSignEstEnPanne() {
        // Arrange
        CachetPdfAdaptateur cachet = cachetPdf();
        vinaSign.mode(VinaSignEssai.Mode.PANNE);

        // Act & Assert
        assertThatThrownBy(() -> cachet.apposer(LOCATAIRE, pdf)).isInstanceOf(VinaSignIndisponible.class);
    }

    @Test
    void doitLireUnRegistreVideSansServeur() {
        // Act
        RegistreVinaSign vide = RegistreVinaSign.lire(new ProprietesVinaSign(null, null, null, null, null), true);

        // Assert
        assertThat(vide.application(LOCATAIRE)).isEmpty();
        assertThat(vide.ancres()).isEmpty();
        assertThat(vide.serveur()).isEmpty();
        assertThatIllegalStateException().isThrownBy(() -> vide.point(JetonsVinaSign.JETON));
    }

    @Test
    void doitPrendreLeServeurPourEmetteurParDefautEtTaireLaCle() {
        // Arrange
        ProprietesVinaSign proprietes = new ProprietesVinaSign("https://vinasign.exemple", "", vinaSign.applications(TENANT),
                vinaSign.ancres(), Duration.ofSeconds(3));

        // Act
        RegistreVinaSign registre = RegistreVinaSign.lire(proprietes, true);

        // Assert
        assertThat(registre.emetteur()).isEqualTo("https://vinasign.exemple");
        assertThat(RegistreVinaSign.lire(new ProprietesVinaSign("https://vinasign.exemple", "https://emetteur.exemple", "", "", null),
                true).emetteur()).isEqualTo("https://emetteur.exemple");
        assertThat(registre.application(LOCATAIRE).orElseThrow()).hasToString("Application[" + VinaSignEssai.CLIENT + "]");
        assertThat(proprietes.toString()).doesNotContain("clePrivee").contains("***");
        assertThat(proprietes.delai()).isEqualTo(Duration.ofSeconds(3));
    }

    /** Coffres qui arrêtent le démarrage (applications, serveur, ancres). */
    static Stream<Arguments> coffresIllisibles() {
        String applications = vinaSign.applications(TENANT);
        String ancres = vinaSign.ancres();
        return Stream.of(
                Arguments.of("JSON illisible", new ProprietesVinaSign("https://v.exemple", "", "{pas du json", ancres, null)),
                Arguments.of("tenant illisible", new ProprietesVinaSign("https://v.exemple", "", "{\"x\": {}}", ancres, null)),
                Arguments.of("clé illisible", new ProprietesVinaSign("https://v.exemple", "", "{\"" + TENANT
                        + "\": {\"clientId\": \"c\", \"clePrivee\": \"AAAA\"}}", ancres, null)),
                Arguments.of("clé non Base64", new ProprietesVinaSign("https://v.exemple", "", "{\"" + TENANT
                        + "\": {\"clientId\": \"c\", \"clePrivee\": \"%%%\"}}", ancres, null)),
                Arguments.of("clé EC hors P-256", new ProprietesVinaSign("https://v.exemple", "", "{\"" + TENANT
                        + "\": {\"clientId\": \"c\", \"clePrivee\": \"" + cleP384() + "\"}}", ancres, null)),
                Arguments.of("client absent", new ProprietesVinaSign("https://v.exemple", "", applications.replace(VinaSignEssai.CLIENT, ""),
                        ancres, null)),
                Arguments.of("serveur absent", new ProprietesVinaSign("", "", applications, ancres, null)),
                Arguments.of("serveur relatif", new ProprietesVinaSign("vinasign", "", applications, ancres, null)),
                Arguments.of("serveur non HTTPS", new ProprietesVinaSign("http://v.exemple", "", applications, ancres, null)),
                Arguments.of("sans ancre", new ProprietesVinaSign("https://v.exemple", "", applications, "", null)),
                Arguments.of("ancre illisible", new ProprietesVinaSign("https://v.exemple", "", applications,
                        "-----BEGIN CERTIFICATE-----\nAAAA\n-----END CERTIFICATE-----\n", null)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("coffresIllisibles")
    void doitArreterLeDemarrageSurUnCoffreIllisible(String cas, ProprietesVinaSign proprietes) {
        // Act & Assert
        assertThatIllegalStateException().as(cas).isThrownBy(() -> RegistreVinaSign.lire(proprietes, true));
    }

    @Test
    void doitRefuserUnCmsIllisibleOuSansSignataireUnique() {
        // Arrange
        VerificateurCmsVinaSign verificateur = new VerificateurCmsVinaSign(registre(vinaSign.serveur()).ancres());

        // Act
        boolean illisible = verificateur.verifier(new byte[] {1, 2, 3}, new byte[32]).isPresent();

        // Assert
        assertThat(illisible).isFalse();
        assertThat(verificateur.verifier(vinaSign.cms(new byte[32]), new byte[32])).hasValueSatisfying(cachet -> assertThat(cachet.certificat())
                .isEqualTo(vinaSign.cachet()));
    }

    /** Clé EC sur la courbe P-384 (PKCS#8, Base64) : refusée, l'assertion exige ES256. */
    private static String cleP384() {
        try {
            java.security.KeyPairGenerator generateur = java.security.KeyPairGenerator.getInstance("EC");
            generateur.initialize(384);
            return Base64.getEncoder().encodeToString(generateur.generateKeyPair().getPrivate().getEncoded());
        } catch (java.security.GeneralSecurityException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static byte[] encode(java.security.cert.X509Certificate certificat) {
        try {
            return certificat.getEncoded();
        } catch (java.security.cert.CertificateEncodingException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    @Test
    void doitObtenirLeJetonParUneCleRsaSansIdentifiantDeCle() {
        // Arrange
        RegistreVinaSign rsa = RegistreVinaSign.lire(new ProprietesVinaSign(vinaSign.serveur(), "", vinaSign.applicationRsa(TENANT),
                vinaSign.ancres(), null), false);
        ScellementVinaSignAdaptateur cachet = new ScellementVinaSignAdaptateur(rsa, client(rsa), new VerificateurCmsVinaSign(rsa.ancres()));

        // Act
        Scelle scelle = cachet.sceller(LOCATAIRE, FORME);

        // Assert
        assertThat(cachet.estIntegre(LOCATAIRE, FORME, scelle)).isTrue();
    }
}
