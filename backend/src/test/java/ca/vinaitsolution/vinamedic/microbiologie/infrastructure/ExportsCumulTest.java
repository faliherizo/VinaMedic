package ca.vinaitsolution.vinamedic.microbiologie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.infrastructure.export.CelluleExport;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue.AntimicrobienCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue.OrganismeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CaseCumulee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CompteInterpretations;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PeriodeAnalyse;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.SeuilIsolats;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.export.adaptateur.CumulCsvAdaptateur;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.export.adaptateur.CumulXlsxAdaptateur;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.export.adaptateur.TableCumulAdaptateur;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exports de l'antibiogramme cumulé (EF-06) : en-têtes traduits, une ligne par case dans l'ordre de l'écran, mention sous le seuil
 * au lieu du % S, CSV neutralisé contre l'injection de formule, XLSX filtrable (filtre automatique) à cellules numériques.
 */
class ExportsCumulTest {

    private static final UUID ECOLI = UUID.randomUUID();
    private static final UUID FORMULE = UUID.randomUUID();
    private final TableCumulAdaptateur table = new TableCumulAdaptateur(messages());

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding(StandardCharsets.UTF_8.name());
        source.setFallbackToSystemLocale(false);
        return source;
    }

    @BeforeEach
    void parlerFrancais() {
        LocaleContextHolder.setLocale(Locale.forLanguageTag("fr-CA"));
    }

    @AfterEach
    void oublierLaLangue() {
        LocaleContextHolder.resetLocaleContext();
    }

    private static final PerimetreCumulVue SANS_FILTRE = new PerimetreCumulVue(List.of(), List.of(), List.of(), List.of(), List.of(),
            List.of());

    private static AntibiogrammeCumuleVue antibiogramme() {
        SeuilIsolats seuil = new SeuilIsolats(3);
        return new AntibiogrammeCumuleVue(new PeriodeAnalyse(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-06-30")), 3, 1,
                List.of(new OrganismeCumule(ECOLI, Optional.of("ECOLI"), Map.of("fr-CA", "Escherichia coli",
                                "en-CA", "Escherichia coli (en)"), 5),
                        new OrganismeCumule(FORMULE, Optional.empty(), Map.of("fr-CA", "=HYPERLINK(\"x\")"), 1)),
                List.of(new AntimicrobienCumule("CEFTRI", Optional.of("CRO"), Map.of(), Optional.of("J01DD")),
                        new AntimicrobienCumule("MERO", Optional.empty(), Map.of(), Optional.empty())),
                List.of(CaseCumulee.calculer(FORMULE, new CodeAntimicrobien("MERO"), new CompteInterpretations(1, 0, 0), seuil),
                        CaseCumulee.calculer(ECOLI, new CodeAntimicrobien("MERO"), new CompteInterpretations(3, 0, 0), seuil),
                        CaseCumulee.calculer(ECOLI, new CodeAntimicrobien("CEFTRI"), new CompteInterpretations(3, 1, 1), seuil)));
    }

    @Test
    void doitEcrireUnCsvTraduitDansLOrdreDeLEcranAvecLaMentionSousLeSeuil() {
        // Arrange
        CumulCsvAdaptateur csv = new CumulCsvAdaptateur(table);

        // Act
        String contenu = new String(csv.produire(antibiogramme(), SANS_FILTRE), StandardCharsets.UTF_8);

        // Assert
        assertThat(contenu).startsWith("\uFEFF").contains("\r\n").endsWith("\r\n");
        assertThat(contenu.substring(1).split("\r\n")).containsExactly("Période;2026-01-01 → 2026-06-30",
                "Seuil minimal d'isolats;3", "Version des paramètres;1", "Installations;Tous", "Unités de soins;Tous",
                "Types de spécimen;Tous", "Organismes;Tous", "Antimicrobiens;Tous", "Classes ATC;Tous", "",
                "Organisme;Antimicrobien;Classe ATC;Premiers isolats de l'organisme;Isolats testés;Sensibles (S);Intermédiaires (I);"
                        + "Résistants (R);% sensibles",
                "Escherichia coli;CRO;J01DD;5;5;3;1;1;60.00",
                "Escherichia coli;MERO;;5;3;3;0;0;100.00",
                "\"'=HYPERLINK(\"\"x\"\")\";MERO;;1;1;1;0;0;Moins de 3 isolats");
        assertThat(csv.format()).isEqualTo("csv");
    }

    @Test
    void doitTraduireEnAnglaisEtRetomberSurLeCodeSansLibelle() {
        // Arrange
        LocaleContextHolder.setLocale(Locale.forLanguageTag("en-CA"));
        AntibiogrammeCumuleVue sansLibelle = new AntibiogrammeCumuleVue(antibiogramme().periode(), 3, 1,
                List.of(new OrganismeCumule(ECOLI, Optional.of("ECOLI"), Map.of(), 5)), antibiogramme().antimicrobiens(),
                List.of(CaseCumulee.calculer(ECOLI, new CodeAntimicrobien("CEFTRI"), new CompteInterpretations(1, 0, 0),
                        new SeuilIsolats(3))));

        // Act
        List<List<CelluleExport>> lignes = table.lignes(sansLibelle);

        // Assert
        assertThat(table.entetes()).first().isEqualTo("Organism");
        assertThat(lignes).singleElement().satisfies(ligne -> {
            assertThat(ligne.getFirst().texte()).isEqualTo("ECOLI");
            assertThat(ligne.getLast().texte()).isEqualTo("Fewer than 3 isolates");
        });
    }

    @Test
    void doitPrendreLeLibelleDeLaLangueDeLaRequete() {
        // Arrange
        LocaleContextHolder.setLocale(Locale.forLanguageTag("en-CA"));

        // Act
        List<List<CelluleExport>> lignes = table.lignes(antibiogramme());

        // Assert
        assertThat(lignes.getFirst().getFirst().texte()).isEqualTo("Escherichia coli (en)");
    }

    @Test
    void doitRetomberSurLIdentifiantDUnOrganismeSansCodeNiLibelle() {
        // Arrange
        AntibiogrammeCumuleVue inconnu = new AntibiogrammeCumuleVue(antibiogramme().periode(), 3, 1,
                List.of(new OrganismeCumule(ECOLI, Optional.empty(), Map.of(), 5)), antibiogramme().antimicrobiens(),
                List.of(CaseCumulee.calculer(ECOLI, new CodeAntimicrobien("MERO"), new CompteInterpretations(4, 0, 0),
                        new SeuilIsolats(3))));

        // Act
        List<List<CelluleExport>> lignes = table.lignes(inconnu);

        // Assert
        assertThat(lignes.getFirst().getFirst().texte()).isEqualTo(ECOLI.toString());
    }

    @Test
    void doitEcrireUnClasseurFiltrableACellulesNumeriques() throws IOException {
        // Arrange
        CumulXlsxAdaptateur xlsx = new CumulXlsxAdaptateur(table);

        // Act
        XSSFWorkbook classeur = new XSSFWorkbook(new ByteArrayInputStream(xlsx.produire(antibiogramme(), SANS_FILTRE)));

        // Assert
        assertThat(classeur.getSheetAt(0).getCTWorksheet().getAutoFilter().getRef()).isEqualTo("A1:I4");
        assertThat(classeur.getSheetAt(0).getPaneInformation().isFreezePane()).isTrue();
        assertThat(cellule(classeur.getSheetAt(0), 0, 0)).isEqualTo("Organisme");
        assertThat(classeur.getSheetAt(0).getRow(1).getCell(8).getNumericCellValue()).isEqualTo(60.0);
        assertThat(classeur.getSheetAt(0).getRow(1).getCell(4).getNumericCellValue()).isEqualTo(5.0);
        assertThat(cellule(classeur.getSheetAt(0), 3, 8)).isEqualTo("Moins de 3 isolats");
        assertThat(classeur.getSheetName(1)).isEqualTo("Périmètre");
        assertThat(cellule(classeur.getSheetAt(1), 2, 1)).isEqualTo("1");
        assertThat(xlsx.format()).isEqualTo("xlsx");
    }

    @Test
    void doitRappelerLePerimetreDemandeNommeEtUnIdentifiantInconnu() {
        // Arrange
        String inconnue = UUID.randomUUID().toString();
        PerimetreCumulVue perimetre = new PerimetreCumulVue(List.of(new PerimetreCumulVue.ValeurNommee("HULL",
                Map.of("fr-CA", "Hôpital de Hull")), new PerimetreCumulVue.ValeurNommee(inconnue, Map.of())), List.of(), List.of(),
                List.of(), List.of("MERO", "CEFTRI"), List.of("J01DD"));

        // Act
        List<List<String>> contexte = table.table(antibiogramme(), perimetre).contexte().lignes();

        // Assert
        assertThat(contexte).contains(List.of("Installations", "Hôpital de Hull, " + inconnue), List.of("Antimicrobiens", "MERO, CEFTRI"),
                List.of("Classes ATC", "J01DD"));
    }

    private static String cellule(Sheet feuille, int ligne, int colonne) {
        return feuille.getRow(ligne).getCell(colonne).getStringCellValue();
    }
}
