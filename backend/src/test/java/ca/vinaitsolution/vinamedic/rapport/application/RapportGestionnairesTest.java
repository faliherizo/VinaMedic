package ca.vinaitsolution.vinamedic.rapport.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.rapport.application.commande.CreerModeleRapportCommande;
import ca.vinaitsolution.vinamedic.rapport.application.commande.ModifierModeleRapportCommande;
import ca.vinaitsolution.vinamedic.rapport.application.commande.gestionnaire.CreerModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.commande.gestionnaire.ModifierModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExecuterModeleRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExecuterRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExporterRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExecuterModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExecuterRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExporterRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ListerModelesRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ListerTypesRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.service.RegistreSources;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ModeleRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TypeRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportIntrouvable;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.RapportTropVolumineux;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinamedic.rapport.doublure.ModeleRapportsMemoire;
import ca.vinaitsolution.vinamedic.rapport.doublure.SourceFixe;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static ca.vinaitsolution.vinamedic.rapport.doublure.RapportFabrique.PHARMACIEN;
import static ca.vinaitsolution.vinamedic.rapport.doublure.RapportFabrique.SUPERUTILISATRICE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Gestionnaires des rapports (VM-15) sur doublures : validation, registre des sources, borne de 2 000 lignes, modèles et exports. */
class RapportGestionnairesTest {

    private static final Instant MAINTENANT = Instant.parse("2026-06-15T14:00:00Z");
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final SaisieRapportValidator.Saisie CONSOMMATION_DU_TRIMESTRE = new SaisieRapportValidator.Saisie("CONSOMMATION",
            Map.of("unites", List.of("U1", "U2")), Optional.of("MOLECULE"), Optional.of(LocalDate.parse("2026-04-01")),
            Optional.of(LocalDate.parse("2026-06-30")), Optional.empty());
    private static final SaisieRapportValidator.Saisie CONSOMMATION_30_JOURS = new SaisieRapportValidator.Saisie("CONSOMMATION",
            Map.of(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(30));

    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final SourceFixe consommation = new SourceFixe(TypeRapport.CONSOMMATION, 3);
    private final SourceFixe alertes = new SourceFixe(TypeRapport.ALERTES, TableauRapportVue.LIGNES_MAXIMALES + 1);
    private final RegistreSources sources = new RegistreSources(List.of(alertes, consommation));
    private final ModeleRapportsMemoire modeles = new ModeleRapportsMemoire();
    private final ExecuterRapportGestionnaire executer = new ExecuterRapportGestionnaire(sources, horloge);
    private final List<ExportRapport.Entete> entetes = new ArrayList<>();
    private final ExportRapport texte = new ExportRapport() {
        @Override
        public String format() {
            return "txt";
        }

        @Override
        public FichierRapportVue exporter(TableauRapportVue tableau, Entete entete) {
            entetes.add(entete);
            return new FichierRapportVue("rapport.txt", "text/plain", Integer.toString(tableau.lignes().size())
                    .getBytes(StandardCharsets.UTF_8));
        }
    };
    private final CreerModeleRapportGestionnaire creer = new CreerModeleRapportGestionnaire(modeles,
            new CreerModeleRapportGestionnaire.Services(sources, UUID::randomUUID, horloge));
    private final ModifierModeleRapportGestionnaire modifier = new ModifierModeleRapportGestionnaire(modeles, sources, horloge);

    private static String champEtCode(Supplier<?> action) {
        try {
            action.get();
            return "aucune erreur";
        } catch (ValidationEchouee erreur) {
            return erreur.erreurs().stream().map(detail -> detail.champ() + ":" + detail.code()).sorted().toList().toString();
        }
    }

    private static SaisieRapportValidator.Saisie saisie(String type, Map<String, List<String>> filtres, Optional<String> regroupement) {
        return new SaisieRapportValidator.Saisie(type, filtres, regroupement, Optional.empty(), Optional.empty(), Optional.of(7));
    }

    private ModeleRapportId modeleCree(String code, SaisieRapportValidator.Saisie saisie) {
        return creer.traiter(new CreerModeleRapportCommande(LOCATAIRE, code, Map.of("fr-CA", "Rapport " + code), saisie,
                SUPERUTILISATRICE)).id();
    }

    @Test
    void doitProduireLeTableauDeLaSourceDuType() {
        // Act
        TableauRapportVue tableau = executer.traiter(new ExecuterRapportRequete(LOCATAIRE, CONSOMMATION_DU_TRIMESTRE, "fr-CA"));

        // Assert
        assertThat(tableau.lignes()).hasSize(3);
        assertThat(consommation.executions()).singleElement().satisfies(execution -> {
            assertThat(execution.periode()).isEqualTo(new PeriodeRapport(LocalDate.parse("2026-04-01"), LocalDate.parse("2026-06-30")));
            assertThat(execution.criteres().filtres().de("unites")).containsExactlyInAnyOrder("U1", "U2");
            assertThat(execution.criteres().regroupement()).contains("MOLECULE");
            assertThat(execution.langue()).isEqualTo("fr-CA");
        });
    }

    @Test
    void doitResoudreUnePeriodeGlissanteAuJourDeLHorloge() {
        // Act
        executer.traiter(new ExecuterRapportRequete(LOCATAIRE, CONSOMMATION_30_JOURS, "en-CA"));

        // Assert
        assertThat(consommation.executions().getFirst().periode())
                .isEqualTo(new PeriodeRapport(LocalDate.parse("2026-05-17"), LocalDate.parse("2026-06-15")));
    }

    @Test
    void doitRefuserUnRapportDePlusDe2000LignesSansLeTronquer() {
        // Arrange
        ExecuterRapportRequete requete = new ExecuterRapportRequete(LOCATAIRE, saisie("ALERTES", Map.of(), Optional.empty()), "fr-CA");

        // Act & Assert
        assertThatThrownBy(() -> executer.traiter(requete)).isInstanceOf(RapportTropVolumineux.class);
    }

    @Test
    void doitRendreToutesLesErreursDeSaisieEnUneFois() {
        // Arrange
        SaisieRapportValidator.Saisie invalide = new SaisieRapportValidator.Saisie("INCONNU", Map.of("unites", List.of(" ")),
                Optional.empty(), Optional.of(LocalDate.parse("2026-06-30")), Optional.of(LocalDate.parse("2026-01-01")), Optional.empty());

        // Act
        String erreurs = champEtCode(() -> executer.traiter(new ExecuterRapportRequete(LOCATAIRE, invalide, "fr-CA")));

        // Assert
        assertThat(erreurs).isEqualTo("[filtres:rapport.filtres.invalides, periode:rapport.periode.invalide, type:rapport.type.inconnu]");
    }

    @Test
    void doitRefuserUnePeriodeFixeIncomplete() {
        // Arrange
        SaisieRapportValidator.Saisie sansFin = new SaisieRapportValidator.Saisie("CONSOMMATION", Map.of(), Optional.empty(),
                Optional.of(LocalDate.parse("2026-01-01")), Optional.empty(), Optional.empty());

        // Act
        String erreurs = champEtCode(() -> executer.traiter(new ExecuterRapportRequete(LOCATAIRE, sansFin, "fr-CA")));

        // Assert
        assertThat(erreurs).isEqualTo("[periode:rapport.periode.invalide]");
    }

    @Test
    void doitAdmettreDesFiltresAbsentsOuSansValeur() {
        // Arrange
        Map<String, List<String>> filtres = new HashMap<>();
        filtres.put("unites", null);
        SaisieRapportValidator.Saisie saisie = new SaisieRapportValidator.Saisie("CONSOMMATION", filtres, Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.of(7));

        // Act
        SaisieRapportValidator.Validee validee = SaisieRapportValidator.valider(saisie);

        // Assert
        assertThat(validee.criteres().filtres().valeurs()).isEmpty();
    }

    @Test
    void doitAdmettreUneSaisieSansFiltres() {
        // Arrange
        SaisieRapportValidator.Saisie saisie = new SaisieRapportValidator.Saisie("ALERTES", null, Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.of(7));

        // Act
        SaisieRapportValidator.Validee validee = SaisieRapportValidator.valider(saisie);

        // Assert
        assertThat(validee.criteres().type()).isEqualTo(TypeRapport.ALERTES);
    }

    @Test
    void doitRefuserUnFiltreQueLaSourceNAdmetPas() {
        // Arrange
        SaisieRapportValidator.Saisie saisie = saisie("CONSOMMATION", Map.of("regles", List.of("R1")), Optional.empty());

        // Act
        String erreurs = champEtCode(() -> executer.traiter(new ExecuterRapportRequete(LOCATAIRE, saisie, "fr-CA")));

        // Assert
        assertThat(erreurs).isEqualTo("[filtres:" + RegistreSources.FILTRE_INCONNU + "]");
    }

    @Test
    void doitRefuserUnRegroupementQueLaSourceNePropose() {
        // Arrange
        SaisieRapportValidator.Saisie saisie = saisie("CONSOMMATION", Map.of(), Optional.of("REGLE"));

        // Act
        String erreurs = champEtCode(() -> executer.traiter(new ExecuterRapportRequete(LOCATAIRE, saisie, "fr-CA")));

        // Assert
        assertThat(erreurs).isEqualTo("[regroupement:" + RegistreSources.REGROUPEMENT_INCONNU + "]");
    }

    @Test
    void doitRefuserUnTypeSansSourceInscrite() {
        // Arrange
        SaisieRapportValidator.Saisie saisie = saisie("RESISTANCE", Map.of(), Optional.empty());

        // Act
        String erreurs = champEtCode(() -> executer.traiter(new ExecuterRapportRequete(LOCATAIRE, saisie, "fr-CA")));

        // Assert
        assertThat(erreurs).isEqualTo("[type:" + RegistreSources.TYPE_INDISPONIBLE + "]");
    }

    @Test
    void doitListerLesTypesInscritsDansLOrdreDuCatalogue() {
        // Act
        List<TypeRapportVue> types = new ListerTypesRapportGestionnaire(sources).traiter();

        // Assert
        assertThat(types).extracting(TypeRapportVue::type).containsExactly("CONSOMMATION", "ALERTES");
        assertThat(types.getFirst().filtres()).containsExactly("unites", "molecules");
        assertThat(types.getFirst().regroupements()).containsExactly("MOLECULE", "UNITE");
    }

    @Test
    void doitCreerUnModeleALaVersionInitiale() {
        // Act
        CreerModeleRapportGestionnaire.Cree cree = creer.traiter(new CreerModeleRapportCommande(LOCATAIRE, "CONSO-30J",
                Map.of("fr-CA", "Consommation 30 jours"), CONSOMMATION_30_JOURS, SUPERUTILISATRICE));

        // Assert
        assertThat(cree.version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(modeles.parId(LOCATAIRE, cree.id())).hasValueSatisfying(modele -> {
            assertThat(modele.definition().periode().joursGlissants()).contains(30);
            assertThat(modele.revision().le()).isEqualTo(MAINTENANT);
        });
    }

    @Test
    void doitRendreLesErreursDuCodeDesLibellesEtDeLaSaisieEnUneFois() {
        // Arrange
        CreerModeleRapportCommande commande = new CreerModeleRapportCommande(LOCATAIRE, "minuscules", Map.of(),
                saisie("INCONNU", Map.of(), Optional.empty()), SUPERUTILISATRICE);

        // Act
        String erreurs = champEtCode(() -> creer.traiter(commande));

        // Assert
        assertThat(erreurs).isEqualTo("[code:rapport.modele.code-invalide, libelles:rapport.modele.libelles-invalides, "
                + "type:rapport.type.inconnu]");
    }

    @Test
    void doitRefuserUnModeleDontLaSourceRefuseLesCriteres() {
        // Arrange
        CreerModeleRapportCommande commande = new CreerModeleRapportCommande(LOCATAIRE, "CONSO", Map.of("fr-CA", "Conso"),
                saisie("CONSOMMATION", Map.of(), Optional.of("REGLE")), SUPERUTILISATRICE);

        // Act
        String erreurs = champEtCode(() -> creer.traiter(commande));

        // Assert
        assertThat(erreurs).isEqualTo("[regroupement:" + RegistreSources.REGROUPEMENT_INCONNU + "]");
    }

    @Test
    void doitModifierUnModeleSurLaVersionLue() {
        // Arrange
        ModeleRapportId id = modeleCree("CONSO-30J", CONSOMMATION_30_JOURS);

        // Act
        VersionAgregat version = modifier.traiter(new ModifierModeleRapportCommande(LOCATAIRE, id, Map.of("fr-CA", "Trimestre"),
                CONSOMMATION_DU_TRIMESTRE, new ModifierModeleRapportCommande.Revue(VersionAgregat.INITIALE, PHARMACIEN)));

        // Assert
        assertThat(version).isEqualTo(VersionAgregat.INITIALE.suivante());
        ModeleRapport relu = modeles.parId(LOCATAIRE, id).orElseThrow();
        assertThat(relu.definition().periode().fixe()).isPresent();
        assertThat(relu.revision().auteur()).contains(PHARMACIEN);
    }

    @Test
    void doitRefuserUneModificationSurUneVersionDepassee() {
        // Arrange
        ModeleRapportId id = modeleCree("CONSO-30J", CONSOMMATION_30_JOURS);
        modifier.traiter(new ModifierModeleRapportCommande(LOCATAIRE, id, Map.of("fr-CA", "Trimestre"), CONSOMMATION_DU_TRIMESTRE,
                new ModifierModeleRapportCommande.Revue(VersionAgregat.INITIALE, PHARMACIEN)));
        ModifierModeleRapportCommande depassee = new ModifierModeleRapportCommande(LOCATAIRE, id, Map.of("fr-CA", "30 jours"),
                CONSOMMATION_30_JOURS, new ModifierModeleRapportCommande.Revue(VersionAgregat.INITIALE, SUPERUTILISATRICE));

        // Act & Assert
        assertThatThrownBy(() -> modifier.traiter(depassee)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitRefuserDeModifierUnModeleIntrouvable() {
        // Arrange
        ModifierModeleRapportCommande commande = new ModifierModeleRapportCommande(LOCATAIRE, new ModeleRapportId(UUID.randomUUID()),
                Map.of("fr-CA", "Trimestre"), CONSOMMATION_DU_TRIMESTRE,
                new ModifierModeleRapportCommande.Revue(VersionAgregat.INITIALE, PHARMACIEN));

        // Act & Assert
        assertThatThrownBy(() -> modifier.traiter(commande)).isInstanceOf(ModeleRapportIntrouvable.class);
    }

    @Test
    void doitRendreLesErreursDeLibellesEtDeSaisieALaModification() {
        // Arrange
        ModeleRapportId id = modeleCree("CONSO-30J", CONSOMMATION_30_JOURS);
        ModifierModeleRapportCommande commande = new ModifierModeleRapportCommande(LOCATAIRE, id, null,
                saisie("INCONNU", Map.of(), Optional.empty()), new ModifierModeleRapportCommande.Revue(VersionAgregat.INITIALE, PHARMACIEN));

        // Act
        String erreurs = champEtCode(() -> modifier.traiter(commande));

        // Assert
        assertThat(erreurs).isEqualTo("[libelles:rapport.modele.libelles-invalides, type:rapport.type.inconnu]");
    }

    @Test
    void doitRefuserUneModificationDontLaSourceRefuseLesFiltres() {
        // Arrange
        ModeleRapportId id = modeleCree("CONSO-30J", CONSOMMATION_30_JOURS);
        ModifierModeleRapportCommande commande = new ModifierModeleRapportCommande(LOCATAIRE, id, Map.of("fr-CA", "Conso"),
                saisie("CONSOMMATION", Map.of("regles", List.of("R1")), Optional.empty()),
                new ModifierModeleRapportCommande.Revue(VersionAgregat.INITIALE, PHARMACIEN));

        // Act
        String erreurs = champEtCode(() -> modifier.traiter(commande));

        // Assert
        assertThat(erreurs).isEqualTo("[filtres:" + RegistreSources.FILTRE_INCONNU + "]");
    }

    @Test
    void doitExecuterUnModeleSurSaPeriodeGlissanteDuJour() {
        // Arrange
        ModeleRapportId id = modeleCree("CONSO-30J", CONSOMMATION_30_JOURS);
        ExecuterModeleRapportGestionnaire gestionnaire = new ExecuterModeleRapportGestionnaire(modeles, executer);

        // Act
        Optional<TableauRapportVue> tableau = gestionnaire.traiter(new ExecuterModeleRapportRequete(LOCATAIRE, id, "en-CA"));

        // Assert
        assertThat(tableau).hasValueSatisfying(rendu -> assertThat(rendu.lignes()).hasSize(3));
        assertThat(consommation.executions().getFirst().periode().au()).isEqualTo(LocalDate.parse("2026-06-15"));
        assertThat(consommation.executions().getFirst().langue()).isEqualTo("en-CA");
    }

    @Test
    void doitTaireLExecutionDUnModeleDUnAutreTenant() {
        // Arrange
        ModeleRapportId id = modeleCree("CONSO-30J", CONSOMMATION_30_JOURS);
        ExecuterModeleRapportGestionnaire gestionnaire = new ExecuterModeleRapportGestionnaire(modeles, executer);

        // Act
        Optional<TableauRapportVue> tableau = gestionnaire.traiter(new ExecuterModeleRapportRequete(
                new LocataireId(UUID.randomUUID()), id, "fr-CA"));

        // Assert
        assertThat(tableau).isEmpty();
    }

    @Test
    void doitListerLesModelesDuTenant() {
        // Arrange
        modeleCree("ZETA", CONSOMMATION_30_JOURS);
        modeleCree("ALPHA", CONSOMMATION_DU_TRIMESTRE);

        // Act
        List<ModeleRapportVue> vues = new ListerModelesRapportGestionnaire(modeles).traiter(LOCATAIRE);

        // Assert
        assertThat(vues).extracting(ModeleRapportVue::code).containsExactly("ALPHA", "ZETA");
    }

    @Test
    void doitExporterLeMemeTableauQuALEcranAvecSonEntete() {
        // Arrange
        ExporterRapportGestionnaire exporter = new ExporterRapportGestionnaire(executer, List.of(texte), horloge);

        // Act
        FichierRapportVue fichier = exporter.traiter(new ExporterRapportRequete(new ExecuterRapportRequete(LOCATAIRE,
                CONSOMMATION_DU_TRIMESTRE, "fr-CA"), "txt"));

        // Assert
        assertThat(new String(fichier.contenu(), StandardCharsets.UTF_8)).isEqualTo("3");
        assertThat(entetes).singleElement().isEqualTo(new ExportRapport.Entete("CONSOMMATION", "2026-04-01 — 2026-06-30", "fr-CA",
                MAINTENANT));
    }

    @Test
    void doitRefuserUnFormatDExportInconnuSurSonChamp() {
        // Arrange
        ExporterRapportGestionnaire exporter = new ExporterRapportGestionnaire(executer, List.of(texte), horloge);
        ExporterRapportRequete requete = new ExporterRapportRequete(new ExecuterRapportRequete(LOCATAIRE, CONSOMMATION_DU_TRIMESTRE,
                "fr-CA"), "docx");

        // Act
        String erreurs = champEtCode(() -> exporter.traiter(requete));

        // Assert
        assertThat(erreurs).isEqualTo("[format:" + ExporterRapportGestionnaire.FORMAT_INCONNU + "]");
    }

    @Test
    void doitRefuserDExporterUnRapportTropVolumineux() {
        // Arrange
        ExporterRapportGestionnaire exporter = new ExporterRapportGestionnaire(executer, List.of(texte), horloge);
        ExporterRapportRequete requete = new ExporterRapportRequete(new ExecuterRapportRequete(LOCATAIRE,
                saisie("ALERTES", Map.of(), Optional.empty()), "fr-CA"), "txt");

        // Act & Assert
        assertThatThrownBy(() -> exporter.traiter(requete)).isInstanceOf(RapportTropVolumineux.class);
    }

    @Test
    void doitProtegerLeContenuDUnFichierExporte() {
        // Arrange
        byte[] octets = {1, 2, 3};
        FichierRapportVue fichier = new FichierRapportVue("r.csv", "text/csv", octets);

        // Act
        octets[0] = 9;

        // Assert
        assertThat(fichier.contenu()).containsExactly(1, 2, 3);
        assertThat(fichier).isEqualTo(new FichierRapportVue("r.csv", "text/csv", new byte[] {1, 2, 3}))
                .hasSameHashCodeAs(new FichierRapportVue("r.csv", "text/csv", new byte[] {1, 2, 3}))
                .isNotEqualTo(new FichierRapportVue("r.csv", "text/csv", new byte[] {1}))
                .isNotEqualTo(new FichierRapportVue("r.xlsx", "text/csv", new byte[] {1, 2, 3}))
                .isNotEqualTo(new FichierRapportVue("r.csv", "text/plain", new byte[] {1, 2, 3}))
                .isNotEqualTo("r.csv");
        assertThat(fichier).hasToString("FichierRapportVue[r.csv, 3 octets]");
    }

    @Test
    void doitRefuserUneLigneDeLargeurDifferenteDesColonnes() {
        // Arrange
        List<TableauRapportVue.Colonne> colonnes = List.of(new TableauRapportVue.Colonne("molecule", TableauRapportVue.Nature.TEXTE));

        // Act & Assert
        assertThatThrownBy(() -> new TableauRapportVue("CONSOMMATION", colonnes, List.of(List.of("A", "1"))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitExigerLesChampsObligatoiresDesRequetesEtCommandes() {
        // Arrange
        List<Runnable> constructions = List.of(
                () -> new ExecuterRapportRequete(null, CONSOMMATION_30_JOURS, "fr-CA"),
                () -> new ExecuterRapportRequete(LOCATAIRE, null, "fr-CA"),
                () -> new ExecuterRapportRequete(LOCATAIRE, CONSOMMATION_30_JOURS, null),
                () -> new ExecuterModeleRapportRequete(null, new ModeleRapportId(UUID.randomUUID()), "fr-CA"),
                () -> new ExecuterModeleRapportRequete(LOCATAIRE, null, "fr-CA"),
                () -> new ExecuterModeleRapportRequete(LOCATAIRE, new ModeleRapportId(UUID.randomUUID()), null),
                () -> new ExporterRapportRequete(null, "csv"),
                () -> new ExporterRapportRequete(new ExecuterRapportRequete(LOCATAIRE, CONSOMMATION_30_JOURS, "fr-CA"), null),
                () -> new CreerModeleRapportCommande(null, "C", Map.of(), CONSOMMATION_30_JOURS, SUPERUTILISATRICE),
                () -> new CreerModeleRapportCommande(LOCATAIRE, "C", Map.of(), null, SUPERUTILISATRICE),
                () -> new CreerModeleRapportCommande(LOCATAIRE, "C", Map.of(), CONSOMMATION_30_JOURS, null),
                () -> new ModifierModeleRapportCommande(null, new ModeleRapportId(UUID.randomUUID()), Map.of(), CONSOMMATION_30_JOURS,
                        new ModifierModeleRapportCommande.Revue(VersionAgregat.INITIALE, PHARMACIEN)),
                () -> new ModifierModeleRapportCommande(LOCATAIRE, null, Map.of(), CONSOMMATION_30_JOURS,
                        new ModifierModeleRapportCommande.Revue(VersionAgregat.INITIALE, PHARMACIEN)),
                () -> new ModifierModeleRapportCommande(LOCATAIRE, new ModeleRapportId(UUID.randomUUID()), Map.of(), null,
                        new ModifierModeleRapportCommande.Revue(VersionAgregat.INITIALE, PHARMACIEN)),
                () -> new ModifierModeleRapportCommande(LOCATAIRE, new ModeleRapportId(UUID.randomUUID()), Map.of(), CONSOMMATION_30_JOURS,
                        null),
                () -> new TableauRapportVue.Colonne(null, TableauRapportVue.Nature.TEXTE),
                () -> new TableauRapportVue.Colonne("molecule", null),
                () -> new TableauRapportVue.Synthese(null, Optional.empty(), 0),
                () -> new TableauRapportVue.Synthese("r", null, 0),
                () -> new TableauRapportVue(null, List.of(), List.of()),
                () -> new TypeRapportVue(null, List.of(), List.of()),
                () -> new FichierRapportVue(null, "text/csv", new byte[0]),
                () -> new FichierRapportVue("r.csv", null, new byte[0]));

        // Act
        long refusees = constructions.stream().filter(RapportGestionnairesTest::estRefusee).count();

        // Assert
        assertThat(refusees).isEqualTo(constructions.size());
    }

    private static boolean estRefusee(Runnable construction) {
        try {
            construction.run();
            return false;
        } catch (NullPointerException attendue) {
            return true;
        }
    }

    @Test
    void doitExigerLesChampsObligatoiresDUneVueDeModele() {
        // Arrange
        ModeleRapportVue.Periode periode = new ModeleRapportVue.Periode(Optional.empty(), Optional.empty(), Optional.of(7));
        UUID id = UUID.randomUUID();
        List<Runnable> constructions = List.of(
                () -> new ModeleRapportVue(null, "C", Map.of(), "ALERTES", Map.of(), Optional.empty(), periode, 1),
                () -> new ModeleRapportVue(id, null, Map.of(), "ALERTES", Map.of(), Optional.empty(), periode, 1),
                () -> new ModeleRapportVue(id, "C", Map.of(), null, Map.of(), Optional.empty(), periode, 1),
                () -> new ModeleRapportVue(id, "C", Map.of(), "ALERTES", Map.of(), null, periode, 1),
                () -> new ModeleRapportVue(id, "C", Map.of(), "ALERTES", Map.of(), Optional.empty(), null, 1));

        // Act
        long refusees = constructions.stream().filter(RapportGestionnairesTest::estRefusee).count();

        // Assert
        assertThat(refusees).isEqualTo(constructions.size());
    }
}
