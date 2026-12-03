package ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.SignataireCmsPdf;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.Empreintes;

import java.util.Optional;

/**
 * CMS du PDF sous la stratégie {@code VINASIGN} (VM-13e, ADR 0062) : l'empreinte de la plage {@code ByteRange} est cachetée et
 * horodatée par VinaSign ; VinaSign indisponible : 503 (l'impression échoue, le dépôt rejouable reprendra), jamais un PDF moins
 * probant. Sans application déclarée pour le tenant, aucun signataire : le PDF est rendu tel quel.
 */
public final class SignataireCmsVinaSign implements SignataireCmsPdf {

    /** Nom inscrit au dictionnaire de signature ; le titulaire du cachet figure dans le certificat inclus. */
    static final String NOM = "VinaSign";

    private final RegistreVinaSign registre;
    private final ClientVinaSign client;

    public SignataireCmsVinaSign(RegistreVinaSign registre, ClientVinaSign client) {
        this.registre = registre;
        this.client = client;
    }

    @Override
    public StrategieSignature strategie() {
        return StrategieSignature.VINASIGN;
    }

    @Override
    public Optional<Signataire> pour(LocataireId locataire) {
        return registre.application(locataire).map(application -> new Signataire(NOM,
                contenu -> client.signer(locataire, Empreintes.sha256(contenu)).cms()));
    }
}
