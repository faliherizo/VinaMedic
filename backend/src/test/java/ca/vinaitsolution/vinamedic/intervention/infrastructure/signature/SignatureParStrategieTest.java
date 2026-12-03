package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.CertificatInvalide;
import ca.vinaitsolution.vinamedic.intervention.doublure.NotesMemoire;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.SignataireCmsEtablissement;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.adaptateur.CachetPdfAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesSignatureNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementCertificatAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementEd25519Adaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementParStrategieAdaptateur;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.bouncycastle.asn1.ASN1InputStream;
import org.bouncycastle.asn1.cms.ContentInfo;
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Aiguillage du scellement et cachet PAdES (VM-13d, ADR 0061) : une signature suit la stratégie courante du tenant, une vérification
 * suit l'algorithme du scellé (R-10) ; le PDF d'une version signée sous {@code ETABLISSEMENT} porte une signature CMS détachée
 * vérifiable par le certificat, avec l'attribut signingCertificateV2 (PAdES B-B) ; sinon, le PDF est rendu tel quel.
 */
class SignatureParStrategieTest {

    private static final String CLE_PLATEFORME = "MC4CAQAwBQYDK2VwBCIEIP7EtOVbNzLS8iYjw8ZtmU3eq3XH+iq/FsunAnkjXeQH";
    private static final UUID TENANT = UUID.randomUUID();
    private static final LocataireId LOCATAIRE = new LocataireId(TENANT);
    private static final String FORME = "note|1|pharmacienne|2026-12-02T15:00:00Z|Texte";

    @TempDir
    static Path dossier;

    private static ScellementCertificatAdaptateur etablissement;
    private static ScellementCertificatAdaptateur expire;
    private static ScellementCertificatAdaptateur cleDiscordante;
    private static byte[] pdf;

    private final ScellementEd25519Adaptateur plateforme = ScellementEd25519Adaptateur.depuis(new ProprietesSignatureNotes(CLE_PLATEFORME,
            List.of()));
    private final NotesMemoire parametres = new NotesMemoire();

    @BeforeAll
    static void preparer() throws IOException {
        HorlogeReglable horloge = new HorlogeReglable(Instant.now());
        etablissement = new ScellementCertificatAdaptateur(MagasinCertificats.lire(CertificatsEssai.generer(dossier, "EC", "-1d", 30)
                .coffre(TENANT)), horloge);
        expire = new ScellementCertificatAdaptateur(MagasinCertificats.lire(CertificatsEssai.generer(dossier, "RSA", "-10d", 2)
                .coffre(TENANT)), horloge);
        MagasinCertificats.Courant cleEc = etablissement.valide(LOCATAIRE).orElseThrow();
        MagasinCertificats.Courant certificatRsa = MagasinCertificats.lire(CertificatsEssai.generer(dossier, "RSA", "-1d", 30)
                .coffre(TENANT)).courant(LOCATAIRE).orElseThrow();
        cleDiscordante = new ScellementCertificatAdaptateur(new MagasinCertificats(Map.of(LOCATAIRE, new MagasinCertificats.Courant(
                cleEc.cle(), certificatRsa.certificat(), certificatRsa.chaine(), certificatRsa.identifiant())), Map.of()), horloge);
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            document.save(sortie);
            pdf = sortie.toByteArray();
        }
    }

    /** Ce qu'un lecteur PDF vérifie du cachet : sous-filtre, signature valide par le certificat inclus, signingCertificateV2, heure. */
    private record CachetLu(String sousFiltre, boolean estVerifie, boolean aCertificatSignataire, Instant instant) {
    }

    private static CachetLu lireCachet(byte[] cachete) throws Exception {
        try (PDDocument document = Loader.loadPDF(cachete)) {
            PDSignature signature = document.getLastSignatureDictionary();
            CMSSignedData cms = new CMSSignedData(new CMSProcessableByteArray(signature.getSignedContent(cachete)),
                    ContentInfo.getInstance(new ASN1InputStream(signature.getContents()).readObject()));
            SignerInformation signataire = cms.getSignerInfos().getSigners().iterator().next();
            X509CertificateHolder certificat = (X509CertificateHolder) cms.getCertificates().getMatches(signataire.getSID()).iterator()
                    .next();
            return new CachetLu(signature.getSubFilter(), signataire.verify(new JcaSimpleSignerInfoVerifierBuilder().build(certificat)),
                    signataire.getSignedAttributes().get(PKCSObjectIdentifiers.id_aa_signingCertificateV2) != null,
                    signature.getSignDate().toInstant());
        }
    }

    private ScellementParStrategieAdaptateur aiguilleur() {
        return new ScellementParStrategieAdaptateur(List.of(plateforme, etablissement), parametres);
    }

    private CachetPdfAdaptateur cachet(ScellementCertificatAdaptateur certificats, Instant instant) {
        return new CachetPdfAdaptateur(List.of(new SignataireCmsEtablissement(certificats)), parametres, new HorlogeReglable(instant));
    }

    private void choisir(StrategieSignature strategie) {
        parametres.enregistrer(LOCATAIRE, ParametresNotes.AUCUN.avecSignature(strategie));
    }

    @Test
    void doitScellerParLaPlateformeParDefaut() {
        // Act
        Scelle scelle = aiguilleur().sceller(LOCATAIRE, FORME);

        // Assert
        assertThat(scelle.algorithme()).isEqualTo(ScellementEd25519Adaptateur.ALGORITHME);
        assertThat(aiguilleur().estIntegre(LOCATAIRE, FORME, scelle)).isTrue();
    }

    @Test
    void doitScellerParLeCertificatSousLaStrategieEtablissement() {
        // Arrange
        choisir(StrategieSignature.ETABLISSEMENT);

        // Act
        Scelle scelle = aiguilleur().sceller(LOCATAIRE, FORME);

        // Assert
        assertThat(scelle.algorithme()).isEqualTo("SHA256withECDSA");
        assertThat(aiguilleur().estIntegre(LOCATAIRE, FORME, scelle)).isTrue();
    }

    @Test
    void doitVerifierSousLaStrategieDuScelleApresUnChangementDeStrategie() {
        // Arrange
        Scelle parPlateforme = aiguilleur().sceller(LOCATAIRE, FORME);
        choisir(StrategieSignature.ETABLISSEMENT);
        Scelle parEtablissement = aiguilleur().sceller(LOCATAIRE, FORME);
        choisir(StrategieSignature.PLATEFORME);

        // Act
        boolean plateformeIntegre = aiguilleur().estIntegre(LOCATAIRE, FORME, parPlateforme);

        // Assert
        assertThat(plateformeIntegre).isTrue();
        assertThat(aiguilleur().estIntegre(LOCATAIRE, FORME, parEtablissement)).isTrue();
        assertThat(aiguilleur().estIntegre(LOCATAIRE, FORME + " modifié", parEtablissement)).isFalse();
    }

    @Test
    void doitRendreLePdfTelQuelSousLaStrategiePlateforme() {
        // Act
        byte[] rendu = cachet(etablissement, Instant.now()).apposer(LOCATAIRE, pdf);

        // Assert
        assertThat(rendu).isSameAs(pdf);
    }

    @Test
    void doitRendreLePdfTelQuelSansCertificatValide() {
        // Arrange
        choisir(StrategieSignature.ETABLISSEMENT);

        // Act
        byte[] rendu = cachet(expire, Instant.now()).apposer(LOCATAIRE, pdf);

        // Assert
        assertThat(rendu).isSameAs(pdf);
    }

    @Test
    void doitApposerUneSignaturePadesVerifiableParLeCertificat() throws Exception {
        // Arrange
        choisir(StrategieSignature.ETABLISSEMENT);
        Instant instant = Instant.parse("2026-12-02T15:00:00Z");

        // Act
        byte[] cachete = cachet(etablissement, instant).apposer(LOCATAIRE, pdf);

        // Assert
        assertThat(cachete).startsWith(pdf);
        assertThat(lireCachet(cachete)).isEqualTo(new CachetLu(PDSignature.SUBFILTER_ETSI_CADES_DETACHED.getName(), true, true, instant));
    }

    @Test
    void doitArreterUneSignatureDontLaCleNeCorrespondPasAuCertificat() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> cleDiscordante.sceller(LOCATAIRE, FORME));
    }

    @Test
    void doitArreterUnCachetPdfDontLaCleNeCorrespondPasAuCertificat() {
        // Arrange
        choisir(StrategieSignature.ETABLISSEMENT);
        CachetPdfAdaptateur cachet = cachet(cleDiscordante, Instant.now());

        // Act & Assert
        assertThatThrownBy(() -> cachet.apposer(LOCATAIRE, pdf)).isInstanceOf(UncheckedIOException.class);
    }

    @Test
    void doitRendreLePdfTelQuelSousUneStrategieSansSignataireCms() {
        // Arrange
        choisir(StrategieSignature.VINASIGN);

        // Act
        byte[] rendu = cachet(etablissement, Instant.now()).apposer(LOCATAIRE, pdf);

        // Assert
        assertThat(rendu).isSameAs(pdf);
    }

    @Test
    void doitDireQuUnScelleQuAucunScelleurNeReconnaitNEstPasIntegre() {
        // Arrange
        Scelle scelle = aiguilleur().sceller(LOCATAIRE, FORME);

        // Act
        boolean estIntegre = aiguilleur().estIntegre(LOCATAIRE, FORME, new Scelle(scelle.empreinte(), scelle.sceau(), "MD5withRSA",
                scelle.cle()));

        // Assert
        assertThat(estIntegre).isFalse();
    }

    @Test
    void doitArreterUneSignatureSousUneStrategieSansScelleur() {
        // Arrange
        choisir(StrategieSignature.VINASIGN);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> aiguilleur().sceller(LOCATAIRE, FORME));
    }

    @Test
    void doitDireLaDisponibiliteParLeScelleurDeLaStrategie() {
        // Act
        aiguilleur().exigerDisponible(LOCATAIRE, StrategieSignature.ETABLISSEMENT);

        // Assert
        assertThatThrownBy(() -> aiguilleur().exigerDisponible(new LocataireId(UUID.randomUUID()), StrategieSignature.ETABLISSEMENT))
                .isInstanceOf(CertificatInvalide.class);
        assertThatCode(() -> aiguilleur().exigerDisponible(new LocataireId(UUID.randomUUID()), StrategieSignature.PLATEFORME))
                .doesNotThrowAnyException();
    }

    @Test
    void doitArreterLeCachetDUnPdfIllisible() {
        // Arrange
        choisir(StrategieSignature.ETABLISSEMENT);
        CachetPdfAdaptateur cachet = cachet(etablissement, Instant.now());

        // Act & Assert
        assertThatThrownBy(() -> cachet.apposer(LOCATAIRE, new byte[] {1, 2, 3})).isInstanceOf(UncheckedIOException.class);
    }
}
