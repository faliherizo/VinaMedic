package ca.vinaitsolution.vinamedic.rapport.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.pdf.ArchivagePdf;
import ca.vinaitsolution.vinamedic.commun.infrastructure.pdf.DocumentPdf;
import ca.vinaitsolution.vinamedic.commun.infrastructure.pdf.PolicesPdf;
import ca.vinaitsolution.vinamedic.commun.infrastructure.pdf.RedactionPdf;
import ca.vinaitsolution.vinamedic.commun.infrastructure.pdf.StructurePdf;
import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import org.apache.pdfbox.pdmodel.PDDocument;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.EcritureFichier;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.EntetesRapport;
import org.springframework.context.MessageSource;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** PDF/A-2b balisé d'un rapport (EF-06, ADR 0055) : titre, période, tableau aux en-têtes répétés, « produit le … — page n de N ». */
public class ExportPdfAdaptateur implements ExportRapport {

    private static final DateTimeFormatter INSTANT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final MessageSource messages;
    private final Polices polices;
    private final ZoneId fuseau;

    /** Police Noto Sans normale et grasse (TrueType), lues une fois au démarrage. */
    public static final class Polices {

        private final byte[] normale;
        private final byte[] grasse;

        public Polices(byte[] normale, byte[] grasse) {
            this.normale = normale.clone();
            this.grasse = grasse.clone();
        }
    }

    public ExportPdfAdaptateur(MessageSource messages, Polices polices, ZoneId fuseau) {
        this.messages = messages;
        this.polices = polices;
        this.fuseau = fuseau;
    }

    @Override
    public String format() {
        return "pdf";
    }

    @Override
    public FichierRapportVue exporter(TableauRapportVue tableau, Entete entete) {
        Locale langue = Locale.forLanguageTag(entete.langue());
        String titre = EntetesRapport.titre(messages, entete);
        String pied = messages.getMessage("rapport.pdf.pied", new Object[] {INSTANT.format(entete.produitLe().atZone(fuseau))}, langue);
        List<String> preambule = Stream.concat(Stream.of(messages.getMessage("rapport.pdf.periode", new Object[] {entete.periode()},
                langue)), tableau.syntheses().stream().map(synthese -> messages.getMessage("rapport.synthese." + synthese.code(),
                new Object[] {synthese.valeur().orElse("—"), synthese.points()}, langue))).toList();
        DocumentPdf document = new DocumentPdf(titre, entete.langue(), preambule, EntetesRapport.colonnes(messages, tableau, entete.langue()),
                tableau.lignes(), pied + " — {0} / {1}");
        byte[] octets = EcritureFichier.octets(sortie -> {
            try (PDDocument pdf = new PDDocument()) {
                StructurePdf structure = StructurePdf.preparer(pdf, titre, entete.langue());
                ArchivagePdf.appliquer(pdf, titre + "|" + entete.produitLe());
                new RedactionPdf(pdf, PolicesPdf.charger(pdf, polices.normale.clone(), polices.grasse.clone()), structure).rediger(document);
                structure.achever();
                pdf.save(sortie);
            }
        });
        return new FichierRapportVue(EntetesRapport.nom(entete, "pdf"), "application/pdf", octets);
    }
}
