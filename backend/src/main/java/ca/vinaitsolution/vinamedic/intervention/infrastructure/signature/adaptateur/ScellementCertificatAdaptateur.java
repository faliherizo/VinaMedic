package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CertificatsEtablissement;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CertificatVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.CertificatInvalide;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.MagasinCertificats;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.Set;

/**
 * Cachet de l'établissement (VM-13d, ADR 0061) : empreinte SHA-256 de la forme canonique (comme le sceau de la plateforme), signée par
 * la clé du certificat courant du tenant — SHA256withRSA ou SHA256withECDSA selon la clé —, identifiée par l'empreinte du certificat.
 * Le certificat doit être valide à l'instant de signer (sinon 409, aucune signature partielle) ; une note se vérifie ensuite avec le
 * certificat déclaré de cet identifiant, même expiré depuis ou retiré (la validité s'apprécie à la signature).
 */
public final class ScellementCertificatAdaptateur implements CertificatsEtablissement {

    public static final Set<String> ALGORITHMES = Set.of("SHA256withRSA", "SHA256withECDSA");

    private final MagasinCertificats magasin;
    private final Horloge horloge;

    public ScellementCertificatAdaptateur(MagasinCertificats magasin, Horloge horloge) {
        this.magasin = magasin;
        this.horloge = horloge;
    }

    public Scelle sceller(LocataireId locataire, String formeCanonique) {
        MagasinCertificats.Courant courant = valide(locataire).orElseThrow(CertificatInvalide::new);
        String empreinte = empreinte(formeCanonique);
        String algorithme = algorithme(courant.certificat().getPublicKey());
        try {
            Signature signataire = Signature.getInstance(algorithme);
            signataire.initSign(courant.cle());
            signataire.update(empreinte.getBytes(StandardCharsets.US_ASCII));
            return new Scelle(empreinte, Base64.getEncoder().encodeToString(signataire.sign()), algorithme,
                    MagasinCertificats.identifiant(courant.certificat()));
        } catch (GeneralSecurityException impossible) {
            throw new IllegalStateException("Signature par le certificat impossible", impossible);
        }
    }

    public boolean estIntegre(LocataireId locataire, String formeCanonique, Scelle scelle) {
        Optional<X509Certificate> certificat = magasin.declare(locataire, scelle.cle())
                .filter(declare -> algorithme(declare.getPublicKey()).equals(scelle.algorithme()));
        if (certificat.isEmpty() || !empreinte(formeCanonique).equals(scelle.empreinte())) {
            return false;
        }
        try {
            Signature verificateur = Signature.getInstance(scelle.algorithme());
            verificateur.initVerify(certificat.get().getPublicKey());
            verificateur.update(scelle.empreinte().getBytes(StandardCharsets.US_ASCII));
            return verificateur.verify(Base64.getDecoder().decode(scelle.sceau()));
        } catch (GeneralSecurityException | IllegalArgumentException illisible) {
            return false;
        }
    }

    @Override
    public Optional<CertificatVue> courant(LocataireId locataire) {
        return magasin.courant(locataire).map(MagasinCertificats.Courant::certificat).map(certificat -> new CertificatVue(
                certificat.getSubjectX500Principal().getName(), certificat.getIssuerX500Principal().getName(),
                certificat.getNotBefore().toInstant(), certificat.getNotAfter().toInstant(), MagasinCertificats.identifiant(certificat)));
    }

    /** Certificat courant du tenant, s'il est valide maintenant. */
    public Optional<MagasinCertificats.Courant> valide(LocataireId locataire) {
        Instant maintenant = horloge.maintenant();
        return magasin.courant(locataire).filter(courant -> !maintenant.isBefore(courant.certificat().getNotBefore().toInstant())
                && !maintenant.isAfter(courant.certificat().getNotAfter().toInstant()));
    }

    /** Algorithme de signature d'une clé : RSA ou courbe elliptique. */
    public static String algorithme(PublicKey cle) {
        return "EC".equals(cle.getAlgorithm()) ? "SHA256withECDSA" : "SHA256withRSA";
    }

    private static String empreinte(String formeCanonique) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(formeCanonique.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException impossible) {
            throw new IllegalStateException("SHA-256 indisponible", impossible);
        }
    }
}
