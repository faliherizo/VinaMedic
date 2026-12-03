package ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CachetPdf;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.Empreintes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.MagasinCertificats;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementCertificatAdaptateur;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.SignatureOptions;
import org.bouncycastle.asn1.DERSet;
import org.bouncycastle.asn1.cms.Attribute;
import org.bouncycastle.asn1.cms.AttributeTable;
import org.bouncycastle.asn1.ess.ESSCertIDv2;
import org.bouncycastle.asn1.ess.SigningCertificateV2;
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cms.CMSException;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.DefaultSignedAttributeTableGenerator;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.security.GeneralSecurityException;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

/**
 * Cachet PAdES du PDF d'une version signée (VM-13d, ADR 0061) : sous la stratégie {@code ETABLISSEMENT}, une signature CMS détachée
 * ({@code ETSI.CAdES.detached}, attribut {@code signingCertificateV2} : PAdES B-B) par le certificat courant et valide du tenant, chaîne
 * incluse, ajoutée par enregistrement incrémental (le PDF/A reste intact). Sans cette stratégie, ou sans certificat valide à
 * l'impression (la note reste signée et vérifiable : sa mention l'est toujours), le PDF est rendu tel quel.
 */
public final class CachetPdfAdaptateur implements CachetPdf {

    private static final int TAILLE_SIGNATURE = 2 * SignatureOptions.DEFAULT_SIGNATURE_SIZE;

    private final ScellementCertificatAdaptateur certificats;
    private final ParametresNotesRepository parametres;
    private final Horloge horloge;

    public CachetPdfAdaptateur(ScellementCertificatAdaptateur certificats, ParametresNotesRepository parametres, Horloge horloge) {
        this.certificats = certificats;
        this.parametres = parametres;
        this.horloge = horloge;
    }

    @Override
    public byte[] apposer(LocataireId locataire, byte[] pdf) {
        if (parametres.lire(locataire).signature() != StrategieSignature.ETABLISSEMENT) {
            return pdf;
        }
        return certificats.valide(locataire).map(courant -> signer(pdf, courant)).orElse(pdf);
    }

    private byte[] signer(byte[] pdf, MagasinCertificats.Courant courant) {
        try (PDDocument document = Loader.loadPDF(pdf); ByteArrayOutputStream sortie = new ByteArrayOutputStream();
             SignatureOptions options = new SignatureOptions()) {
            PDSignature signature = new PDSignature();
            signature.setFilter(PDSignature.FILTER_ADOBE_PPKLITE);
            signature.setSubFilter(PDSignature.SUBFILTER_ETSI_CADES_DETACHED);
            signature.setName(courant.certificat().getSubjectX500Principal().getName());
            Calendar instant = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
            instant.setTimeInMillis(horloge.maintenant().toEpochMilli());
            signature.setSignDate(instant);
            options.setPreferredSignatureSize(TAILLE_SIGNATURE);
            document.addSignature(signature, contenu -> cms(contenu, courant), options);
            document.saveIncremental(sortie);
            return sortie.toByteArray();
        } catch (IOException impossible) {
            throw new UncheckedIOException(impossible);
        }
    }

    /** CMS détaché du contenu couvert : signataire, attribut signingCertificateV2 (SHA-256 du certificat), chaîne. */
    private static byte[] cms(InputStream contenu, MagasinCertificats.Courant courant) throws IOException {
        try {
            ESSCertIDv2 identifiant = new ESSCertIDv2(Empreintes.sha256(courant.certificat().getEncoded()));
            AttributeTable attributs = new AttributeTable(new Attribute(PKCSObjectIdentifiers.id_aa_signingCertificateV2,
                    new DERSet(new SigningCertificateV2(identifiant))));
            CMSSignedDataGenerator generateur = new CMSSignedDataGenerator();
            generateur.addSignerInfoGenerator(new JcaSignerInfoGeneratorBuilder(new JcaDigestCalculatorProviderBuilder().build())
                    .setSignedAttributeGenerator(new DefaultSignedAttributeTableGenerator(attributs))
                    .build(new JcaContentSignerBuilder(ScellementCertificatAdaptateur.algorithme(courant.certificat().getPublicKey()))
                            .build(courant.cle()), courant.certificat()));
            generateur.addCertificates(new JcaCertStore(courant.chaine()));
            return generateur.generate(new CMSProcessableByteArray(contenu.readAllBytes()), false).getEncoded();
        } catch (GeneralSecurityException | OperatorCreationException | CMSException impossible) {
            throw new IOException("Cachet CMS impossible", impossible);
        }
    }
}
