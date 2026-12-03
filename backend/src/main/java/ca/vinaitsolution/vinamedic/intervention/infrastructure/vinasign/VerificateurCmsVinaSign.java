package ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.MagasinCertificats;
import org.bouncycastle.asn1.cms.Attribute;
import org.bouncycastle.asn1.cms.CMSAttributes;
import org.bouncycastle.asn1.cms.Time;
import org.bouncycastle.asn1.nist.NISTObjectIdentifiers;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cms.CMSException;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder;
import org.bouncycastle.operator.OperatorCreationException;

import java.security.GeneralSecurityException;
import java.security.cert.X509Certificate;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Vérification hors ligne d'un CMS d'empreinte rendu par VinaSign (VM-13e, ADR 0062, R-12, R-13) : un seul signataire, condensé
 * SHA-256, attribut {@code messageDigest} égal à l'empreinte attendue, signature valide par le certificat inclus, ce certificat est
 * une ancre déclarée ou émis par l'une d'elles, et l'heure de signature tombe dans sa période de validité. Jamais d'appel à VinaSign :
 * une note se vérifie même s'il est indisponible. Rend le cachet vérifié (certificat et identifiant), sinon vide.
 */
public final class VerificateurCmsVinaSign {

    private final List<X509Certificate> ancres;

    /** Certificat du cachet qui a signé, et son identifiant (début de son empreinte SHA-256, comme un certificat d'établissement). */
    public record Cachet(X509Certificate certificat, String identifiant) {
    }

    public VerificateurCmsVinaSign(List<X509Certificate> ancres) {
        this.ancres = List.copyOf(ancres);
    }

    public Optional<Cachet> verifier(byte[] cms, byte[] sha256) {
        try {
            CMSSignedData donnees = new CMSSignedData(Map.of(NISTObjectIdentifiers.id_sha256, sha256), cms);
            Collection<SignerInformation> signataires = donnees.getSignerInfos().getSigners();
            return signataires.stream().filter(signataire -> signataires.size() == 1)
                    .filter(signataire -> NISTObjectIdentifiers.id_sha256.getId().equals(signataire.getDigestAlgOID())).findFirst()
                    .flatMap(signataire -> titulaire(donnees, signataire).flatMap(titulaire -> cachet(signataire, titulaire)));
        } catch (CMSException | IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }

    private static Optional<X509CertificateHolder> titulaire(CMSSignedData donnees, SignerInformation signataire) {
        Collection<?> trouves = donnees.getCertificates().getMatches(signataire.getSID());
        return trouves.stream().findFirst().map(X509CertificateHolder.class::cast);
    }

    /** Cachet retenu si son certificat est de confiance, sa signature valide (messageDigest compris) et son heure dans sa période. */
    private Optional<Cachet> cachet(SignerInformation signataire, X509CertificateHolder titulaire) {
        try {
            X509Certificate certificat = new JcaX509CertificateConverter().getCertificate(titulaire);
            Optional<Attribute> heure = Optional.ofNullable(signataire.getSignedAttributes())
                    .map(attributs -> attributs.get(CMSAttributes.signingTime));
            boolean estRetenu = estAncre(certificat) && heure.isPresent()
                    && signataire.verify(new JcaSimpleSignerInfoVerifierBuilder().build(certificat))
                    && estDansSaPeriode(certificat, Time.getInstance(heure.get().getAttrValues().getObjectAt(0)).getDate());
            return estRetenu ? Optional.of(new Cachet(certificat, MagasinCertificats.identifiant(certificat.getEncoded())))
                    : Optional.empty();
        } catch (GeneralSecurityException | CMSException | OperatorCreationException | IllegalArgumentException invalide) {
            return Optional.empty();
        }
    }

    private boolean estAncre(X509Certificate certificat) {
        return ancres.stream().anyMatch(ancre -> ancre.equals(certificat) || estEmisPar(certificat, ancre));
    }

    private static boolean estEmisPar(X509Certificate certificat, X509Certificate ancre) {
        try {
            certificat.verify(ancre.getPublicKey());
            return certificat.getIssuerX500Principal().equals(ancre.getSubjectX500Principal());
        } catch (GeneralSecurityException autreEmetteur) {
            return false;
        }
    }

    private static boolean estDansSaPeriode(X509Certificate certificat, Date heure) {
        return !heure.before(certificat.getNotBefore()) && !heure.after(certificat.getNotAfter());
    }
}
