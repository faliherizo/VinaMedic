package ca.vinaitsolution.vinamedic.microbiologie.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.DefinirParametresCumulCommande;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire.DefinirParametresCumulGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ExportAntibiogrammeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.ExporterAntibiogrammeCumuleRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.LireOptionsCumulRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.LireParametresCumulRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.CalculerAntibiogrammeCumuleGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.ExporterAntibiogrammeCumuleGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LibellesAntibiogrammeGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LireOptionsCumulGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LireParametresCumulGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.FichierCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.OptionsCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ParametresCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeCumuleMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammesMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.ParametresCumulMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.VoisinsMicrobiologie;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Paramètres de l'antibiogramme cumulé, valeurs proposées aux filtres et export (VM-14). */
class ParametresEtExportCumulTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ParametresCumulMemoire parametres = new ParametresCumulMemoire();
    private final VoisinsMicrobiologie voisins = new VoisinsMicrobiologie(locataire);
    private final DefinirParametresCumulGestionnaire definition = new DefinirParametresCumulGestionnaire(parametres, voisins, voisins,
            new HorlogeReglable(Instant.parse("2026-11-20T15:00:00Z")));
    private final LireParametresCumulGestionnaire lecture = new LireParametresCumulGestionnaire(parametres, voisins, voisins);
    private final UUID ecouvillon = UUID.randomUUID();

    @BeforeEach
    void designerLesSpecimens() {
        voisins.valeurFixe(voisins.catalogueSpecimens(), ecouvillon, "ECOUV-R", true);
    }

    private VersionAgregat definir(Optional<Integer> seuil, List<UUID> specimens, VersionAgregat lue) {
        return definition.traiter(new DefinirParametresCumulCommande(locataire, seuil, specimens, lue, new Acteur("alice")));
    }

    @Test
    void doitDefinirUneNouvelleVersionEtLaRelireAvecLesSpecimensProposes() {
        // Arrange
        VersionAgregat nouvelle = definir(Optional.of(3), List.of(ecouvillon), VersionAgregat.INITIALE);

        // Act
        ParametresCumulVue lus = lecture.traiter(new LireParametresCumulRequete(locataire));

        // Assert
        assertThat(nouvelle).isEqualTo(new VersionAgregat(1));
        assertThat(lus.seuilMinimal()).isEqualTo(3);
        assertThat(lus.specimensDepistage()).containsExactly(ecouvillon);
        assertThat(lus.version()).isEqualTo(1);
        assertThat(lus.specimens()).extracting(ValeurCatalogueVue::id).containsExactly(ecouvillon);
    }

    @Test
    void doitRendreLesParametresDeLaNormeSansCatalogueDesSpecimens() {
        // Arrange
        LireParametresCumulGestionnaire sansCatalogue = new LireParametresCumulGestionnaire(parametres,
                new VoisinsMicrobiologie(locataire), voisins);

        // Act
        ParametresCumulVue lus = sansCatalogue.traiter(new LireParametresCumulRequete(locataire));

        // Assert
        assertThat(lus.seuilMinimal()).isEqualTo(30);
        assertThat(lus.specimens()).isEmpty();
        assertThat(lus.version()).isZero();
    }

    @Test
    void doitRapporterLeSeuilAbsentEtLeSpecimenInconnuEnUneFois() {
        // Arrange
        List<UUID> inconnu = List.of(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definir(Optional.empty(), inconnu,
                VersionAgregat.INITIALE)).satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                new ErreurChamp("seuilMinimal", "commun.validation.requis"),
                new ErreurChamp("specimensDepistage", "microbiologie.cumul.specimen-inconnu")));
    }

    @Test
    void doitRefuserUnSeuilHorsBornes() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definir(Optional.of(0), List.of(),
                VersionAgregat.INITIALE)).satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                new ErreurChamp("seuilMinimal", "microbiologie.cumul.seuil-invalide")));
    }

    @Test
    void doitRefuserUneDefinitionSurUneVersionDepassee() {
        // Arrange
        definir(Optional.of(3), List.of(), VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> definir(Optional.of(5), List.of(),
                VersionAgregat.INITIALE));
    }

    @Test
    void doitProposerLesValeursEnVigueurDesCataloguesEtLesClassesDesAntimicrobiens() {
        // Arrange
        UUID installation = UUID.randomUUID();
        UUID organismes = voisins.catalogueOrganismes();
        UUID ecoli = UUID.randomUUID();
        voisins.valeurFixe(organismes, ecoli, "ECOLI", true);
        voisins.valeurFixe(organismes, UUID.randomUUID(), "ANCIEN", false);
        UUID antibiotiques = voisins.catalogueAntibiotiques();
        voisins.valeurFixe(antibiotiques, UUID.randomUUID(), "MERO", true);
        voisins.valeurFixe(antibiotiques, UUID.randomUUID(), "CEFTRI", true);
        voisins.valeurFixe(antibiotiques, UUID.randomUUID(), "RETIRE", true);
        voisins.antimicrobien("MERO", "MEM", "J01DH02");
        voisins.antimicrobien("CEFTRI", "CRO", "J01DD04");
        RepertoireInstallations structure = new Structure(new InstallationVue(installation, "HULL", "Hôpital de Hull",
                LocalDate.parse("2020-01-01"), Optional.empty(), true, Optional.empty()),
                new UniteVue(UUID.randomUUID(), installation, "4E", "Médecine 4e"));
        LireOptionsCumulGestionnaire options = new LireOptionsCumulGestionnaire(structure, voisins,
                voisins, new LibellesAntibiogrammeGestionnaire(voisins, voisins,
                voisins));

        // Act
        OptionsCumulVue vue = options.traiter(new LireOptionsCumulRequete(locataire));

        // Assert
        assertThat(vue.installations()).extracting(InstallationVue::id).containsExactly(installation);
        assertThat(vue.unites()).extracting(UniteVue::code).containsExactly("4E");
        assertThat(vue.typesSpecimen()).extracting(ValeurCatalogueVue::id).containsExactly(ecouvillon);
        assertThat(vue.organismes()).extracting(ValeurCatalogueVue::id).containsExactly(ecoli);
        assertThat(vue.antimicrobiens()).extracting(AntimicrobienPublieVue::code).containsExactly("CEFTRI", "MERO");
        assertThat(vue.classesAtc()).containsExactly("J01DD", "J01DH");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"csv", "xlsx"})
    void doitExporterLeCalculAuFormatDemandeSousUnNomTireDeLaPeriode(String format) {
        // Arrange
        ExporterAntibiogrammeCumuleGestionnaire export = export();

        // Act
        FichierCumulVue fichier = export.traiter(new ExporterAntibiogrammeCumuleRequete(locataire, filtres(), Optional.of(format)));

        // Assert
        assertThat(fichier.nom()).isEqualTo("antibiogramme-cumule-2026-01-01-2026-06-30");
        assertThat(fichier.format()).isEqualTo(format);
        assertThat(new String(fichier.contenu(), StandardCharsets.UTF_8)).isEqualTo(format + ":30:");
    }

    @Test
    void doitNommerLePerimetreDemandeEtGarderUnIdentifiantInconnu() {
        // Arrange
        ExporterAntibiogrammeCumuleGestionnaire export = export();
        UUID inconnue = UUID.randomUUID();
        CriteresCumul filtres = new CriteresCumul(Optional.of(LocalDate.parse("2026-01-01")), Optional.of(LocalDate.parse("2026-06-30")),
                List.of(UUID.fromString("0f3c2b1a-0000-4000-8000-00000000aaa1"), inconnue), List.of(), List.of(), List.of(), List.of(),
                List.of());

        // Act
        FichierCumulVue fichier = export.traiter(new ExporterAntibiogrammeCumuleRequete(locataire, filtres, Optional.of("csv")));

        // Assert
        assertThat(new String(fichier.contenu(), StandardCharsets.UTF_8)).isEqualTo("csv:30:HULL," + inconnue);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"pdf", ""})
    void doitRefuserUnFormatInconnuOuAbsent(String format) {
        // Arrange
        ExporterAntibiogrammeCumuleGestionnaire export = export();
        ExporterAntibiogrammeCumuleRequete requete = new ExporterAntibiogrammeCumuleRequete(locataire, filtres(),
                Optional.of(format).filter(texte -> !texte.isEmpty()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> export.traiter(requete))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("format",
                        "microbiologie.cumul.format-invalide")));
    }

    private ExporterAntibiogrammeCumuleGestionnaire export() {
        CalculerAntibiogrammeCumuleGestionnaire calcul = new CalculerAntibiogrammeCumuleGestionnaire(parametres,
                (tenant, unites, periode, limite) -> new LotPresencesVue(List.of(), false), new AntibiogrammeCumuleMemoire(new AntibiogrammesMemoire()),
                new LibellesAntibiogrammeGestionnaire(voisins, voisins, voisins));
        UUID hull = UUID.fromString("0f3c2b1a-0000-4000-8000-00000000aaa1");
        RepertoireInstallations structure = new Structure(new InstallationVue(hull, "HULL", "Hôpital de Hull", LocalDate.parse("2020-01-01"),
                Optional.empty(), true, Optional.empty()), new UniteVue(UUID.randomUUID(), hull, "4E", "Médecine 4e"));
        LireOptionsCumulGestionnaire options = new LireOptionsCumulGestionnaire(structure, voisins, voisins,
                new LibellesAntibiogrammeGestionnaire(voisins, voisins, voisins));
        return new ExporterAntibiogrammeCumuleGestionnaire(calcul, options, List.of(new Format("csv"), new Format("xlsx")));
    }

    private static CriteresCumul filtres() {
        return new CriteresCumul(Optional.of(LocalDate.parse("2026-01-01")), Optional.of(LocalDate.parse("2026-06-30")), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of());
    }

    /** Format d'essai : rend son code, le seuil appliqué et les installations du périmètre (code, ou identifiant inconnu). */
    private record Format(String format) implements ExportAntibiogrammeCumule {

        @Override
        public byte[] produire(AntibiogrammeCumuleVue antibiogramme, PerimetreCumulVue perimetre) {
            return (format + ":" + antibiogramme.seuilMinimal() + ":" + perimetre.installations().stream()
                    .map(PerimetreCumulVue.ValeurNommee::code).collect(java.util.stream.Collectors.joining(",")))
                    .getBytes(StandardCharsets.UTF_8);
        }
    }

    /** Structure fixe du tenant : une installation, une unité. */
    private record Structure(InstallationVue installation, UniteVue unite) implements RepertoireInstallations {

        @Override
        public Optional<InstallationVue> installation(LocataireId locataire, String installationId) {
            return Optional.of(installation);
        }

        @Override
        public Optional<UniteVue> unite(LocataireId locataire, String installationId, String codeUnite) {
            return Optional.of(unite);
        }

        @Override
        public List<InstallationVue> installations(LocataireId locataire) {
            return List.of(installation);
        }

        @Override
        public List<UniteVue> unites(LocataireId locataire) {
            return List.of(unite);
        }
    }
}
