package ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.ApplicationsVinaSign;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ApplicationVinaSignVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.VinaSignNonConfigure;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.Empreintes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.ScelleurNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.ClientVinaSign;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.RegistreVinaSign;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.VerificateurCmsVinaSign;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Cachet VinaSign (VM-13e, ADR 0062) : empreinte SHA-256 de la forme canonique (comme les autres stratégies) cachetée par
 * l'organisation du tenant chez VinaSign ; le scellé retient le CMS (Base64) et l'empreinte du certificat du cachet. La vérification
 * se fait hors ligne, par les ancres déclarées (R-13), et la disponibilité exige une application déclarée pour le tenant.
 */
public final class ScellementVinaSignAdaptateur implements ScelleurNotes, ApplicationsVinaSign {

    public static final String ALGORITHME = "CAdES-VinaSign";

    private final RegistreVinaSign registre;
    private final ClientVinaSign client;
    private final VerificateurCmsVinaSign verificateur;

    public ScellementVinaSignAdaptateur(RegistreVinaSign registre, ClientVinaSign client, VerificateurCmsVinaSign verificateur) {
        this.registre = registre;
        this.client = client;
        this.verificateur = verificateur;
    }

    @Override
    public StrategieSignature strategie() {
        return StrategieSignature.VINASIGN;
    }

    @Override
    public boolean reconnait(Scelle scelle) {
        return ALGORITHME.equals(scelle.algorithme());
    }

    @Override
    public Scelle sceller(LocataireId locataire, String formeCanonique) {
        byte[] empreinte = empreinte(formeCanonique);
        ClientVinaSign.CmsVerifie cachete = client.signer(locataire, empreinte);
        return new Scelle(HexFormat.of().formatHex(empreinte), Base64.getEncoder().encodeToString(cachete.cms()), ALGORITHME,
                cachete.cachet().identifiant());
    }

    @Override
    public boolean estIntegre(LocataireId locataire, String formeCanonique, Scelle scelle) {
        byte[] empreinte = empreinte(formeCanonique);
        if (!HexFormat.of().formatHex(empreinte).equals(scelle.empreinte())) {
            return false;
        }
        return cms(scelle).flatMap(cms -> verificateur.verifier(cms, empreinte)).map(VerificateurCmsVinaSign.Cachet::identifiant)
                .filter(scelle.cle()::equals).isPresent();
    }

    @Override
    public void exigerDisponible(LocataireId locataire) {
        registre.application(locataire).orElseThrow(VinaSignNonConfigure::new);
    }

    @Override
    public Optional<ApplicationVinaSignVue> application(LocataireId locataire) {
        return registre.application(locataire).map(application -> new ApplicationVinaSignVue(registre.serveur(),
                application.clientId()));
    }

    private static byte[] empreinte(String formeCanonique) {
        return Empreintes.sha256(formeCanonique.getBytes(StandardCharsets.UTF_8));
    }

    private static Optional<byte[]> cms(Scelle scelle) {
        try {
            return Optional.of(Base64.getDecoder().decode(scelle.sceau()));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }
}
