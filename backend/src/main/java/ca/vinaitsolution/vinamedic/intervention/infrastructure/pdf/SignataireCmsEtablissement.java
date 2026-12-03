package ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.Empreintes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.MagasinCertificats;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementCertificatAdaptateur;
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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.GeneralSecurityException;
import java.util.Optional;

/**
 * CMS du PDF sous la stratégie {@code ETABLISSEMENT} (VM-13d, ADR 0061) : signature détachée par le certificat courant et valide du
 * tenant, attribut {@code signingCertificateV2} (PAdES B-B), chaîne incluse. Sans certificat valide à l'impression, aucun signataire :
 * le PDF est rendu tel quel (la note reste signée et vérifiable).
 */
public final class SignataireCmsEtablissement implements SignataireCmsPdf {

    private final ScellementCertificatAdaptateur certificats;

    public SignataireCmsEtablissement(ScellementCertificatAdaptateur certificats) {
        this.certificats = certificats;
    }

    @Override
    public StrategieSignature strategie() {
        return StrategieSignature.ETABLISSEMENT;
    }

    @Override
    public Optional<Signataire> pour(LocataireId locataire) {
        return certificats.valide(locataire).map(courant -> new Signataire(courant.certificat().getSubjectX500Principal().getName(),
                contenu -> cms(contenu, courant)));
    }

    /** CMS détaché du contenu couvert : signataire, attribut signingCertificateV2 (SHA-256 du certificat), chaîne. */
    private static byte[] cms(byte[] contenu, MagasinCertificats.Courant courant) {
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
            return generateur.generate(new CMSProcessableByteArray(contenu), false).getEncoded();
        } catch (GeneralSecurityException | OperatorCreationException | CMSException | IOException impossible) {
            throw new UncheckedIOException(new IOException("Cachet CMS impossible", impossible));
        }
    }
}
