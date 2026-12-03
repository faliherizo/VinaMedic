package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.commun.infrastructure.codebarre.Code128;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentNoteVue;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.adaptateur.RenduNotePdfAdaptateur;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.contentstream.operator.Operator;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdfparser.PDFStreamParser;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * PDF d'une note (EF-16, ADR 0054) relu par PDFBox : contenu minimal et libellés traduits, PDF/A-2b (intention sRGB, XMP pdfaid,
 * polices incorporées), balisage (langue, arbre de structure), Code 128 dessinés pour le dossier, l'admission et le type de document.
 */
class RenduNotePdfAdaptateurTest {

    private static final Instant PRODUIT = Instant.parse("2026-06-15T18:30:00Z");
    private static final String NOM_LONG = "Tremblay-Desrosiers-Lavoie-Bouchard-Gagnon";

    private final RenduNotePdfAdaptateur rendu = new RenduNotePdfAdaptateur(messages(),
            new RenduNotePdfAdaptateur.Polices(police("NotoSans-Regular.ttf"), police("NotoSans-Bold.ttf")), ZoneId.of("America/Toronto"));

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messages.setFallbackToSystemLocale(false);
        return messages;
    }

    private static byte[] police(String fichier) {
        try (InputStream flux = new ClassPathResource("polices/" + fichier).getInputStream()) {
            return flux.readAllBytes();
        } catch (IOException erreur) {
            throw new IllegalStateException(erreur);
        }
    }

    private static DocumentNoteVue document(String langue, String contenu, Optional<DocumentNoteVue.Signature> signature) {
        return new DocumentNoteVue(new DocumentNoteVue.Usager(Optional.of("D-0042"), Optional.of("V-123"), Optional.of("TREM40010199"),
                NOM_LONG, "Marie-Ève-Geneviève-Anne-Catherine", LocalDate.parse("1940-01-01"), Optional.of("Féminin")),
                new DocumentNoteVue.TypeDocument("NOTE-ATB", "Note d'antibiogouvernance"), contenu, signature,
                new DocumentNoteVue.Edition(langue, PRODUIT, 2));
    }

    /** Ce qu'un lecteur relit d'un PDF : texte, XMP, intention de sortie, langue, structure, identifiant, polices, pages, barres. */
    private record Relu(String texte, String xmp, List<String> intentions, String langue, boolean estBalise, int identifiants,
                        boolean estPoliceIncorporee, int pages, long barresPremierePage) {
    }

    private static Relu relire(byte[] octets) {
        try (PDDocument pdf = Loader.loadPDF(octets)) {
            PDPage premiere = pdf.getPage(0);
            PDFont police = premiere.getResources().getFont(premiere.getResources().getFontNames().iterator().next());
            return new Relu(new PDFTextStripper().getText(pdf), new String(pdf.getDocumentCatalog().getMetadata().toByteArray(),
                    StandardCharsets.UTF_8), pdf.getDocumentCatalog().getOutputIntents().stream()
                    .map(intention -> intention.getOutputConditionIdentifier()).toList(), pdf.getDocumentCatalog().getLanguage(),
                    pdf.getDocumentCatalog().getStructureTreeRoot() != null, pdf.getDocument().getTrailer().getCOSArray(COSName.ID).size(),
                    police.isEmbedded(), pdf.getNumberOfPages(), rectangles(premiere));
        } catch (IOException erreur) {
            throw new IllegalStateException(erreur);
        }
    }

    /** Nombre de rectangles remplis (barres) dans le contenu de la page. */
    private static long rectangles(PDPage page) throws IOException {
        List<Object> jetons = new ArrayList<>(new PDFStreamParser(page).parse());
        return jetons.stream().filter(jeton -> jeton instanceof Operator operateur && "re".equals(operateur.getName())).count();
    }

    /** Barres d'un code : un élément sur deux des largeurs, barre d'abord. */
    private static long barres(String valeur) {
        return (Code128.largeurs(valeur).size() + 1) / 2;
    }

    @Test
    void doitPorterLeContenuMinimalEtLaMentionDeSignature() {
        // Act
        byte[] octets = rendu.produire(document("fr-CA", "Révision de l'antibiothérapie.\n\nRecommandation : passer à la ceftriaxone.",
                Optional.of(new DocumentNoteVue.Signature("Léa Roy", PRODUIT, 2, "0123456789abcdef".repeat(4)))));

        // Assert
        Relu relu = relire(octets);
        assertThat(relu.texte()).contains("Note d'antibiogouvernance", "N° de dossier : D-0042", "N° d'admission : V-123",
                "N° d'assurance maladie : TREM40010199", "Nom : " + NOM_LONG, "Prénom : Marie-Ève-Geneviève-Anne-Catherine",
                "Date de naissance : 1940-01-01", "Sexe : Féminin", "Type de document : NOTE-ATB",
                "passer à la ceftriaxone", "Signée par Léa Roy le 2026-06-15 14:30 (version 2) — empreinte 0123456789abcdef",
                "Produit le 2026-06-15 14:30 — page 1 de 1");
        assertThat(relu.barresPremierePage()).isEqualTo(barres("D-0042") + barres("V-123") + barres("NOTE-ATB"));
    }

    @Test
    void doitEtreUnPdfA2bBaliseAuxPolicesIncorporees() {
        // Act
        byte[] octets = rendu.produire(document("en-CA", "Note", Optional.empty()));

        // Assert
        Relu relu = relire(octets);
        assertThat(relu.xmp()).contains("<pdfaid:part>2</pdfaid:part>", "<pdfaid:conformance>B</pdfaid:conformance>",
                "<pdfuaid:part>1</pdfuaid:part>", "Note d'antibiogouvernance");
        assertThat(relu.intentions()).containsExactly("sRGB IEC61966-2.1");
        assertThat(relu.langue()).isEqualTo("en-CA");
        assertThat(relu.estBalise()).isTrue();
        assertThat(relu.identifiants()).isEqualTo(2);
        assertThat(relu.estPoliceIncorporee()).isTrue();
        assertThat(relu.texte()).contains("Chart number : D-0042", "Unsigned draft (version 2)", "Produced on 2026-06-15 14:30 — page 1 of 1");
    }

    @Test
    void doitPaginerUneLongueNoteEtNeDessinerAucunCodePourUneValeurAbsenteOuHorsJeu() {
        // Arrange
        String longue = String.join("\n", java.util.Collections.nCopies(120, "Ligne de suivi clinique assez longue pour remplir la page."));
        DocumentNoteVue sansNumeros = new DocumentNoteVue(new DocumentNoteVue.Usager(Optional.of("Dossier-é"), Optional.empty(),
                Optional.empty(), "Côté", "Ève", LocalDate.parse("1940-01-01"), Optional.empty()),
                new DocumentNoteVue.TypeDocument("NOTE-ATB", "Note"), longue, Optional.empty(), new DocumentNoteVue.Edition("fr-CA", PRODUIT, 1));

        // Act
        byte[] octets = rendu.produire(sansNumeros);

        // Assert
        Relu relu = relire(octets);
        assertThat(relu.pages()).isGreaterThan(1);
        assertThat(relu.texte()).contains("N° d'admission : Non renseigné", "Sexe : Non renseigné", "page 2 de " + relu.pages());
        assertThat(relu.barresPremierePage()).isEqualTo(barres("NOTE-ATB"));
    }

    @Test
    void doitSignalerUnePoliceIllisiblePlutotQueProduireUnPdfIncomplet() {
        // Arrange
        RenduNotePdfAdaptateur sansPolice = new RenduNotePdfAdaptateur(messages(), new RenduNotePdfAdaptateur.Polices(new byte[] {1, 2, 3},
                new byte[] {1, 2, 3}), ZoneId.of("America/Toronto"));
        DocumentNoteVue document = document("fr-CA", "Note", Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> sansPolice.produire(document)).isInstanceOf(UncheckedIOException.class);
    }

    @Test
    void doitPorterSurLaPageSuivanteUnCodeABarresQuiNeTientPlusEnBasDePage() {
        // Arrange
        String titreDeVingtNeufLignes = String.join(" ", Collections.nCopies(29, "M".repeat(20)));
        DocumentNoteVue modele = document("fr-CA", "Note", Optional.empty());
        DocumentNoteVue document = new DocumentNoteVue(modele.usager(), new DocumentNoteVue.TypeDocument("NOTE-ATB", titreDeVingtNeufLignes),
                "Note", Optional.empty(), modele.edition());

        // Act
        byte[] octets = rendu.produire(document);

        // Assert
        Relu relu = relire(octets);
        assertThat(relu.pages()).isEqualTo(2);
        assertThat(relu.barresPremierePage()).isZero();
        assertThat(relu.texte()).contains("N° de dossier : D-0042", "Type de document : NOTE-ATB");
    }
}
