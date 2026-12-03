package ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CachetPdf;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.SignataireCmsPdf;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.SignatureOptions;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TimeZone;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Cachet PAdES du PDF d'une version signée (VM-13d, ADR 0061 ; VM-13e, ADR 0062) : sous une stratégie qui a un signataire CMS
 * (certificat de l'établissement, cachet VinaSign), une signature CMS détachée ({@code ETSI.CAdES.detached}) ajoutée par
 * enregistrement incrémental (le PDF/A reste intact). Sans signataire pour la stratégie du tenant, ou sans signataire utilisable à
 * l'impression (la note reste signée et vérifiable : sa mention l'est toujours), le PDF est rendu tel quel.
 */
public final class CachetPdfAdaptateur implements CachetPdf {

    /** Place réservée au CMS : chaîne de certificats et jeton d'horodatage compris (VinaSign réserve la même). */
    private static final int TAILLE_SIGNATURE = 32_768;

    private final Map<StrategieSignature, SignataireCmsPdf> signataires;
    private final ParametresNotesRepository parametres;
    private final Horloge horloge;

    public CachetPdfAdaptateur(List<SignataireCmsPdf> signataires, ParametresNotesRepository parametres, Horloge horloge) {
        this.signataires = signataires.stream().collect(Collectors.toUnmodifiableMap(SignataireCmsPdf::strategie, Function.identity()));
        this.parametres = parametres;
        this.horloge = horloge;
    }

    @Override
    public byte[] apposer(LocataireId locataire, byte[] pdf) {
        return Optional.ofNullable(signataires.get(parametres.lire(locataire).signature()))
                .flatMap(signataire -> signataire.pour(locataire)).map(signataire -> signer(pdf, signataire)).orElse(pdf);
    }

    private byte[] signer(byte[] pdf, SignataireCmsPdf.Signataire signataire) {
        try (PDDocument document = Loader.loadPDF(pdf); ByteArrayOutputStream sortie = new ByteArrayOutputStream();
             SignatureOptions options = new SignatureOptions()) {
            PDSignature signature = new PDSignature();
            signature.setFilter(PDSignature.FILTER_ADOBE_PPKLITE);
            signature.setSubFilter(PDSignature.SUBFILTER_ETSI_CADES_DETACHED);
            signature.setName(signataire.nom());
            Calendar instant = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
            instant.setTimeInMillis(horloge.maintenant().toEpochMilli());
            signature.setSignDate(instant);
            options.setPreferredSignatureSize(TAILLE_SIGNATURE);
            document.addSignature(signature, contenu -> signataire.cms().signer(contenu.readAllBytes()), options);
            document.saveIncremental(sortie);
            return sortie.toByteArray();
        } catch (IOException impossible) {
            throw new UncheckedIOException(impossible);
        }
    }
}
