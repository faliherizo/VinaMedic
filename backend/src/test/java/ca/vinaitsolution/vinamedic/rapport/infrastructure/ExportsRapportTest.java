package ca.vinaitsolution.vinamedic.rapport.infrastructure;

import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.EcritureFichier;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.adaptateur.ExportCsvAdaptateur;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.adaptateur.ExportPdfAdaptateur;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.adaptateur.ExportXlsxAdaptateur;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.io.ClassPathResource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Exports d'un rapport (VM-15, EF-06) relus : CSV pour Excel neutralisé, classeur typé, PDF/A-2b balisé paginé. */
class ExportsRapportTest {

    private static final Instant PRODUIT = Instant.parse("2026-06-15T18:30:00Z");
    private static final TableauRapportVue CONSOMMATION = new TableauRapportVue("CONSOMMATION",
            List.of(new TableauRapportVue.Colonne("molecule", TableauRapportVue.Nature.TEXTE),
                    new TableauRapportVue.Colonne("ddd", TableauRapportVue.Nature.NOMBRE),
                    new TableauRapportVue.Colonne("dotPour1000", TableauRapportVue.Nature.NOMBRE)),
            List.of(List.of("Amoxicilline; acide clavulanique", "12.35", ""), List.of("=HYPERLINK(\"x\")", "-3.5", "41.17")));
    private static final List<String> TOUTES_LES_COLONNES = List.of("molecule", "classe_atc", "unite", "installation", "ddd", "dot", "lot",
            "dddPour1000", "dotPour1000", "lotPour1000", "joursPresence", "regle", "etat.NOUVELLE", "etat.VUE", "etat.REPORTEE",
            "etat.TRAITEE", "etat.IMPERTINENTE", "total", "type", "resultat", "nombre", "organisme", "antimicrobien", "sensibles",
            "intermediaires", "resistants", "pourcentageSensible", "niveau", "periode", "pourcentageResistant", "incidencePour10000");

    private final ResourceBundleMessageSource messages = messages();

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messages.setFallbackToSystemLocale(false);
        messages.setUseCodeAsDefaultMessage(false);
        return messages;
    }

    private static byte[] police(String fichier) {
        try (InputStream flux = new ClassPathResource("polices/" + fichier).getInputStream()) {
            return flux.readAllBytes();
        } catch (IOException erreur) {
            throw new IllegalStateException(erreur);
        }
    }

    private static ExportRapport.Entete entete(String langue) {
        return new ExportRapport.Entete("CONSOMMATION", "2026-04-01 — 2026-06-30", langue, PRODUIT);
    }

    private ExportPdfAdaptateur pdf() {
        return new ExportPdfAdaptateur(messages, new ExportPdfAdaptateur.Polices(police("NotoSans-Regular.ttf"),
                police("NotoSans-Bold.ttf")), ZoneId.of("America/Toronto"));
    }

    /** Ce qu'un lecteur relit d'un PDF : texte, XMP, langue, structure, pages. */
    private record Relu(String texte, String xmp, String langue, boolean estBalise, int pages) {
    }

    private static Relu relire(byte[] octets) {
        try (PDDocument document = Loader.loadPDF(octets)) {
            return new Relu(new PDFTextStripper().getText(document), new String(document.getDocumentCatalog().getMetadata().toByteArray(),
                    StandardCharsets.UTF_8), document.getDocumentCatalog().getLanguage(),
                    document.getDocumentCatalog().getStructureTreeRoot() != null, document.getNumberOfPages());
        } catch (IOException erreur) {
            throw new IllegalStateException(erreur);
        }
    }

    private static XSSFSheet feuille(byte[] octets) {
        try (XSSFWorkbook classeur = new XSSFWorkbook(new ByteArrayInputStream(octets))) {
            return classeur.getSheetAt(0);
        } catch (IOException erreur) {
            throw new IllegalStateException(erreur);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"fr-CA", "en-CA"})
    void doitLibellerChaqueColonneDesSourcesDansLesDeuxLangues(String langue) {
        // Act
        List<String> libelles = TOUTES_LES_COLONNES.stream().map(code -> messages.getMessage("rapport.colonne." + code, null,
                Locale.forLanguageTag(langue))).toList();

        // Assert
        assertThat(libelles).doesNotContainNull().allSatisfy(libelle -> assertThat(libelle).isNotBlank().doesNotStartWith("rapport."));
    }

    @Test
    void doitEcrireUnCsvPourExcelAuxEntetesTraduits() {
        // Act
        FichierRapportVue fichier = new ExportCsvAdaptateur(messages).exporter(CONSOMMATION, entete("en-CA"));

        // Assert
        assertThat(new String(fichier.contenu(), StandardCharsets.UTF_8)).isEqualTo("﻿Antimicrobial;DDD;DOT / 1,000 patient-days\r\n"
                + "\"Amoxicilline; acide clavulanique\";12.35;\r\n" + "\"'=HYPERLINK(\"\"x\"\")\";-3.5;41.17\r\n");
        assertThat(fichier.nom()).isEqualTo("rapport-consommation-2026-06-15.csv");
        assertThat(fichier.typeMedia()).isEqualTo("text/csv;charset=UTF-8");
    }

    @Test
    void doitNeutraliserChaqueDebutDeFormuleSaufLesNombres() {
        // Arrange
        TableauRapportVue formules = new TableauRapportVue("ALERTES", List.of(new TableauRapportVue.Colonne("regle",
                TableauRapportVue.Nature.TEXTE)), Stream.of("+1+1", "-A", "@SUM(A1)", "-12", "a\nb", "a\rb", "").map(List::of).toList());

        // Act
        FichierRapportVue fichier = new ExportCsvAdaptateur(messages).exporter(formules, entete("fr-CA"));

        // Assert
        assertThat(new String(fichier.contenu(), StandardCharsets.UTF_8).split("\r\n", -1)).containsExactly("﻿Règle", "'+1+1",
                "'-A", "'@SUM(A1)", "-12", "\"a\nb\"", "\"a\rb\"", "", "");
    }

    @Test
    void doitEcrireUnClasseurAuxMesuresNumeriquesEtEnteteFige() {
        // Act
        FichierRapportVue fichier = new ExportXlsxAdaptateur(messages).exporter(CONSOMMATION, entete("fr-CA"));

        // Assert
        XSSFSheet feuille = feuille(fichier.contenu());
        assertThat(feuille.getSheetName()).isEqualTo("Consommation des antimicrobiens");
        assertThat(feuille.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Antimicrobien");
        assertThat(feuille.getWorkbook().getFontAt(feuille.getRow(0).getCell(0).getCellStyle().getFontIndex()).getBold()).isTrue();
        assertThat(feuille.getRow(1).getCell(1).getCellType()).isEqualTo(CellType.NUMERIC);
        assertThat(feuille.getRow(2).getCell(1).getNumericCellValue()).isEqualTo(-3.5);
        assertThat(feuille.getRow(1).getCell(2).getStringCellValue()).isEmpty();
        assertThat(feuille.getRow(2).getCell(0).getCellType()).isEqualTo(CellType.STRING);
        assertThat(feuille.getPaneInformation().getHorizontalSplitPosition()).isEqualTo((short) 1);
        assertThat(feuille.getCTWorksheet().getAutoFilter().getRef()).isEqualTo("A1:C3");
        assertThat(fichier.nom()).isEqualTo("rapport-consommation-2026-06-15.xlsx");
    }

    @Test
    void doitPoserLeFiltreAutomatiqueSurLEnteteDUnRapportVide() {
        // Arrange
        TableauRapportVue vide = new TableauRapportVue("ALERTES", List.of(new TableauRapportVue.Colonne("regle",
                TableauRapportVue.Nature.TEXTE), new TableauRapportVue.Colonne("total", TableauRapportVue.Nature.NOMBRE)), List.of());

        // Act
        FichierRapportVue fichier = new ExportXlsxAdaptateur(messages).exporter(vide, new ExportRapport.Entete("ALERTES", "—", "fr-CA",
                PRODUIT));

        // Assert
        Sheet feuille = feuille(fichier.contenu());
        assertThat(feuille.getLastRowNum()).isZero();
        assertThat(((XSSFSheet) feuille).getCTWorksheet().getAutoFilter().getRef()).isEqualTo("A1:B2");
        assertThat(feuille.getRow(0)).extracting(Cell::getStringCellValue).containsExactly("Règle", "Total");
    }

    @Test
    void doitProduireUnPdfA2bBaliseTitrePeriodeEtPied() {
        // Act
        FichierRapportVue fichier = pdf().exporter(CONSOMMATION, entete("en-CA"));

        // Assert
        Relu relu = relire(fichier.contenu());
        assertThat(relu.texte()).contains("Antimicrobial consumption", "Period: 2026-04-01 — 2026-06-30", "Antimicrobial", "DDD",
                "Amoxicilline; acide clavulanique", "41.17", "Produced on 2026-06-15 14:30 — 1 / 1");
        assertThat(relu.xmp()).contains("<pdfaid:part>2</pdfaid:part>", "<pdfaid:conformance>B</pdfaid:conformance>");
        assertThat(relu.langue()).isEqualTo("en-CA");
        assertThat(relu.estBalise()).isTrue();
        assertThat(fichier.typeMedia()).isEqualTo("application/pdf");
        assertThat(fichier.nom()).isEqualTo("rapport-consommation-2026-06-15.pdf");
    }

    @Test
    void doitPorterLesSynthesesEnPreambuleDuPdf() {
        // Arrange
        TableauRapportVue correlations = new TableauRapportVue("CORRELATION", CONSOMMATION.colonnes(), CONSOMMATION.lignes(), List.of(
                new TableauRapportVue.Synthese("consommation-resistance", java.util.Optional.of("0.82"), 12),
                new TableauRapportVue.Synthese("consommation-evenements", java.util.Optional.empty(), 2)));

        // Act
        FichierRapportVue fichier = pdf().exporter(correlations, new ExportRapport.Entete("CORRELATION", "—", "fr-CA", PRODUIT));

        // Assert
        assertThat(relire(fichier.contenu()).texte()).contains("entre consommation et résistance (r de Pearson) : 0.82 sur 12 points",
                "entre consommation et événements (r de Pearson) : — sur 2 points");
    }

    @Test
    void doitPaginerUnLongRapportEnRepetantLesEntetes() {
        // Arrange
        TableauRapportVue long1 = new TableauRapportVue("ALERTES", List.of(new TableauRapportVue.Colonne("regle",
                TableauRapportVue.Nature.TEXTE), new TableauRapportVue.Colonne("total", TableauRapportVue.Nature.NOMBRE)),
                Collections.nCopies(150, List.of("Durée de traitement", "3")));

        // Act
        FichierRapportVue fichier = pdf().exporter(long1, new ExportRapport.Entete("ALERTES", "—", "fr-CA", PRODUIT));

        // Assert
        Relu relu = relire(fichier.contenu());
        assertThat(relu.pages()).isGreaterThan(1);
        assertThat(relu.texte()).contains("Produit le 2026-06-15 14:30 — " + relu.pages() + " / " + relu.pages());
        assertThat(relu.texte().split("Règle", -1)).hasSize(relu.pages() + 1);
    }

    @Test
    void doitMettreLeRapportEnPaysageAuDelaDeCinqColonnes() {
        // Arrange
        TableauRapportVue large = new TableauRapportVue("ALERTES", Stream.of("regle", "etat.NOUVELLE", "etat.VUE", "etat.REPORTEE",
                "etat.TRAITEE", "etat.IMPERTINENTE", "total").map(code -> new TableauRapportVue.Colonne(code,
                TableauRapportVue.Nature.NOMBRE)).toList(), List.of(List.of("Durée", "1", "2", "3", "4", "5", "15")));

        // Act
        FichierRapportVue fichier = pdf().exporter(large, new ExportRapport.Entete("ALERTES", "—", "fr-CA", PRODUIT));

        // Assert
        assertThat(largeurPremierePage(fichier.contenu())).isGreaterThan(700f);
    }

    @Test
    void doitSignalerUnePoliceIllisibleSansProduireDeFichier() {
        // Arrange
        ExportPdfAdaptateur casse = new ExportPdfAdaptateur(messages, new ExportPdfAdaptateur.Polices(new byte[] {1, 2, 3},
                new byte[] {4, 5, 6}), ZoneId.of("America/Toronto"));
        ExportRapport.Entete entete = entete("fr-CA");

        // Act & Assert
        assertThatThrownBy(() -> casse.exporter(CONSOMMATION, entete)).isInstanceOf(UncheckedIOException.class);
    }

    @Test
    void doitSignalerUneErreurDEcritureDuFichier() {
        // Act & Assert
        assertThatThrownBy(() -> EcritureFichier.octets(sortie -> {
            throw new IOException("disque plein");
        })).isInstanceOf(UncheckedIOException.class).hasRootCauseMessage("disque plein");
    }

    private static float largeurPremierePage(byte[] octets) {
        try (PDDocument document = Loader.loadPDF(octets)) {
            return document.getPage(0).getMediaBox().getWidth();
        } catch (IOException erreur) {
            throw new IllegalStateException(erreur);
        }
    }
}
