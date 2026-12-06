package ca.vinaitsolution.vinamedic.suivi.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.suivi.application.critere.ChampTriListe;
import ca.vinaitsolution.vinamedic.suivi.application.critere.CriteresListeTravail;
import ca.vinaitsolution.vinamedic.suivi.application.port.ExportListeTravail;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ConsulterListeTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ExporterListeTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireValeursFiltresListeRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ConsulterListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ExporterListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireValeursFiltresListeGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.vue.FichierListeVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ValeursFiltresListeVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListeTropVolumineuse;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FiltresUsagersListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;
import ca.vinaitsolution.vinamedic.suivi.doublure.AtelierListes;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.COLLEGUE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.entree;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.liste;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.suivi;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Usagers d'une liste composés à la lecture (EF-09, EF-17, CA-2, CA-4, CA-5, CA-6, CA-8, CA-9) : portée, ajouts, retraits,
 * localisation et parcours, alertes, tri, pagination, responsable du suivi, export, bornes et modules désactivés.
 */
class ConsulterListeTravailTest {

    private final AtelierListes atelier = new AtelierListes();
    private final UniteVue medecine = atelier.structure.unite("Hôpital de Sept-Îles", "Médecine 4e est");
    private final UniteVue chirurgie = atelier.structure.unite("Hôpital de Baie-Comeau", "Chirurgie");
    private final ConsulterListeTravailGestionnaire consultation = new ConsulterListeTravailGestionnaire(atelier.portee,
            atelier.composition, atelier.responsables);

    @Test
    void doitComposerLaListeDUneUniteAvecLesAjoutsSansLesRetraitsParPrioriteDAlerte() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.unite(medecine.id()));
        UUID sansAlerte = admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 82));
        UUID urgent = admettreEnMedecine("2026-11-12T09:00", AtelierListes.Clinique.AUCUNE);
        UUID retire = admettreEnMedecine("2026-11-13T09:00", AtelierListes.Clinique.AUCUNE);
        UUID ajoute = atelier.admettre(chirurgie.id(), chirurgie.installationId(), "2026-11-01T08:00", AtelierListes.Clinique.AUCUNE);
        atelier.alerter(urgent, 1);
        atelier.alerter(urgent, 3);
        atelier.alerter(ajoute, 2);
        atelier.depots.ajouter(entree(liste, retire, true, null));
        atelier.depots.ajouter(entree(liste, ajoute, false, "Relais oral ?"));
        atelier.depots.ajouter(suivi(atelier.locataire, urgent, COLLEGUE));
        atelier.annuaire.inscrire(atelier.locataire, "collegue", "Dre Collègue");

        // Act
        Page<UsagerListeVue> page = consulter(liste, CriteresListeTravail.PAR_DEFAUT, new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.elements()).extracting(UsagerListeVue::patientId, UsagerListeVue::origine).containsExactly(
                tuple(urgent, "PORTEE"), tuple(ajoute, "AJOUTE"), tuple(sansAlerte, "PORTEE"));
        UsagerListeVue premier = page.elements().getFirst();
        assertThat(premier.alertes()).isEqualTo(new UsagerListeVue.AlertesVue(2, 2, Optional.of("P1"), Optional.of(1)));
        assertThat(premier.suivi()).map(UsagerListeVue.SuiviVue::responsable).contains(Optional.of("Dre Collègue"));
        assertThat(premier.sejour().orElseThrow().lieu().uniteId()).contains(medecine.id());
        assertThat(premier.sejour().orElseThrow().periode().dureeJours()).isEqualTo(8);
        assertThat(page.elements().get(1).entree()).map(UsagerListeVue.EntreeVue::annotation).contains(Optional.of("Relais oral ?"));
        assertThat(page.elements().get(2).alertes()).isEqualTo(UsagerListeVue.AlertesVue.AUCUNE);
        assertThat(page.elements().get(2).sejour().orElseThrow().clinique().specialite()).map(UsagerListeVue.CodeVue::code)
                .contains("MED");
    }

    @Test
    void doitTrierParAgeDescendantEtPaginerLesValeursAbsentesEnDernier() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.unite(medecine.id()));
        UUID jeune = admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.de("MED", "PNEU", "M", 40));
        UUID age = admettreEnMedecine("2026-11-10T10:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 90));
        admettreEnMedecine("2026-11-10T11:00", AtelierListes.Clinique.AUCUNE);

        // Act
        Page<UsagerListeVue> page = consulter(liste, new CriteresListeTravail(ChampTriListe.AGE, true, false), new Pagination(1, 2));

        // Assert
        assertThat(page.elements()).extracting(UsagerListeVue::patientId).containsExactly(age, jeune);
        assertThat(page.total()).isEqualTo(3);
        assertThat(consulter(liste, new CriteresListeTravail(ChampTriListe.AGE, true, false), new Pagination(3, 2)).elements())
                .isEmpty();
    }

    @Test
    void doitTrierParSexeSpecialiteMotifEtDuree() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.unite(medecine.id()));
        UUID ancien = admettreEnMedecine("2026-11-01T09:00", AtelierListes.Clinique.de("CARD", "IC", "M", 70));
        UUID recent = admettreEnMedecine("2026-11-18T09:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 60));

        // Act
        Page<UsagerListeVue> parDuree = consulter(liste, new CriteresListeTravail(ChampTriListe.DUREE, true, false), new Pagination(1, 20));

        // Assert
        assertThat(parDuree.elements()).extracting(UsagerListeVue::patientId).containsExactly(ancien, recent);
        assertThat(consulter(liste, new CriteresListeTravail(ChampTriListe.SEXE, false, false), new Pagination(1, 20)).elements())
                .extracting(UsagerListeVue::patientId).containsExactly(recent, ancien);
        assertThat(consulter(liste, new CriteresListeTravail(ChampTriListe.SPECIALITE, false, false), new Pagination(1, 20)).elements())
                .extracting(UsagerListeVue::patientId).containsExactly(ancien, recent);
        assertThat(consulter(liste, new CriteresListeTravail(ChampTriListe.MOTIF, true, false), new Pagination(1, 20)).elements())
                .extracting(UsagerListeVue::patientId).containsExactly(recent, ancien);
    }

    @Test
    void doitNeGarderQueLesUsagersDuMotifDAdmissionDemande() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.unite(medecine.id()));
        UUID pneumonie = admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 82));
        admettreEnMedecine("2026-11-10T10:00", AtelierListes.Clinique.de("CARD", "IC", "F", 70));

        // Act
        Page<UsagerListeVue> page = consulter(liste, new CriteresListeTravail(ChampTriListe.PRIORITE, false, false, new FiltresUsagersListe(
                Set.of(), Set.of("PNEU"), Set.of())),
                new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(UsagerListeVue::patientId).containsExactly(pneumonie);
    }

    @Test
    void doitCombinerMedecinMotifEtSpecialiteEnEtEntreFiltresEtEnOuEntreValeurs() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.unite(medecine.id()));
        UUID retenu = admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 82).suiviPar("MD-1"));
        UUID autreMedecin = admettreEnMedecine("2026-11-10T10:00", AtelierListes.Clinique.de("CARD", "IC", "F", 70).suiviPar("MD-2"));
        admettreEnMedecine("2026-11-10T11:00", AtelierListes.Clinique.de("MED", "IC", "M", 60).suiviPar("MD-3"));
        admettreEnMedecine("2026-11-10T12:00", AtelierListes.Clinique.de("MED", "PNEU", "M", 50));
        FiltresUsagersListe filtres = new FiltresUsagersListe(Set.of("MD-1", "MD-2"), Set.of("PNEU", "IC"), Set.of("MED", "CARD"));

        // Act
        Page<UsagerListeVue> page = consulter(liste, new CriteresListeTravail(ChampTriListe.AGE, false, false, filtres),
                new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(UsagerListeVue::patientId).containsExactly(autreMedecin, retenu);
    }

    @Test
    void doitNeRetenirAucunUsagerQuandAucunNeRepondAChaqueFiltre() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.unite(medecine.id()));
        admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 82).suiviPar("MD-1"));
        admettreEnMedecine("2026-11-10T10:00", AtelierListes.Clinique.de("CARD", "IC", "F", 70).suiviPar("MD-2"));
        FiltresUsagersListe filtres = new FiltresUsagersListe(Set.of("MD-1"), Set.of("IC"), Set.of());

        // Act
        Page<UsagerListeVue> page = consulter(liste, new CriteresListeTravail(ChampTriListe.AGE, false, false, filtres),
                new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isZero();
    }

    @Test
    void doitTaireLesValeursDesMembresHorsDeLaPorteeDInstallation() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.personnelle());
        UUID visible = admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 82).suiviPar("MD-1"));
        UUID cache = atelier.admettre(chirurgie.id(), chirurgie.installationId(), "2026-11-10T09:00",
                AtelierListes.Clinique.de("CHIR", "FRAC", "M", 30).suiviPar("MD-9"));
        atelier.depots.ajouter(entree(liste, visible, false, null));
        atelier.depots.ajouter(entree(liste, cache, false, null));
        atelier.restreindreA(medecine.installationId());
        LireValeursFiltresListeGestionnaire valeurs = new LireValeursFiltresListeGestionnaire(atelier.portee, atelier.composition);

        // Act
        ValeursFiltresListeVue proposees = valeurs.traiter(new LireValeursFiltresListeRequete(atelier.locataire, liste.id()));

        // Assert
        assertThat(proposees.medecins()).extracting(UsagerListeVue.MedecinVue::code).containsExactly("MD-1");
        assertThat(proposees.motifs()).extracting(UsagerListeVue.CodeVue::code).containsExactly("PNEU");
        assertThat(proposees.specialites()).extracting(UsagerListeVue.CodeVue::code).containsExactly("MED");
    }

    @Test
    void doitProposerSansDoublonLesValeursPorteesParLesUsagersVisiblesDeLaListe() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.unite(medecine.id()));
        admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 82).suiviPar("MD-2"));
        admettreEnMedecine("2026-11-10T10:00", AtelierListes.Clinique.de("CARD", "IC", "F", 70).suiviPar("MD-1"));
        admettreEnMedecine("2026-11-10T11:00", AtelierListes.Clinique.de("MED", "PNEU", "M", 60).suiviPar("MD-2"));
        admettreEnMedecine("2026-11-10T12:00", AtelierListes.Clinique.AUCUNE);
        atelier.depots.ajouter(entree(liste, atelier.usagerSansSejour(), false, null));
        atelier.admettre(chirurgie.id(), chirurgie.installationId(), "2026-11-01T08:00",
                AtelierListes.Clinique.de("CHIR", "FRAC", "M", 30).suiviPar("MD-9"));
        LireValeursFiltresListeGestionnaire valeurs = new LireValeursFiltresListeGestionnaire(atelier.portee, atelier.composition);

        // Act
        ValeursFiltresListeVue proposees = valeurs.traiter(new LireValeursFiltresListeRequete(atelier.locataire, liste.id()));

        // Assert
        assertThat(proposees.medecins()).extracting(UsagerListeVue.MedecinVue::code, UsagerListeVue.MedecinVue::nom)
                .containsExactly(tuple("MD-1", "Dr MD-1"), tuple("MD-2", "Dr MD-2"));
        assertThat(proposees.motifs()).extracting(UsagerListeVue.CodeVue::code).containsExactly("IC", "PNEU");
        assertThat(proposees.specialites()).extracting(UsagerListeVue.CodeVue::code).containsExactly("CARD", "MED");
    }

    @Test
    void doitNeGarderQueLesUsagersEnAlerte() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.specialite("MED"));
        UUID enAlerte = admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 82));
        admettreEnMedecine("2026-11-10T10:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 70));
        admettreEnMedecine("2026-11-10T11:00", AtelierListes.Clinique.de("CARD", "IC", "F", 70));
        atelier.alerter(enAlerte, 2);

        // Act
        Page<UsagerListeVue> page = consulter(liste, new CriteresListeTravail(ChampTriListe.PRIORITE, false, true), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(UsagerListeVue::patientId).containsExactly(enAlerte);
    }

    @Test
    void doitMontrerLesUsagersAjoutesDUneListePersonnelleSortisOuSansSejour() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.personnelle());
        UUID sorti = admettreEnMedecine("2026-11-01T09:00", AtelierListes.Clinique.AUCUNE);
        atelier.sortir(sorti, "2026-11-04T21:00");
        UUID sansSejour = atelier.usagerSansSejour();
        atelier.depots.ajouter(entree(liste, sorti, false, null));
        atelier.depots.ajouter(entree(liste, sansSejour, false, null));

        // Act
        Page<UsagerListeVue> page = consulter(liste, new CriteresListeTravail(ChampTriListe.DUREE, false, false), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(UsagerListeVue::patientId).containsExactly(sorti, sansSejour);
        UsagerListeVue.SejourVue sejour = page.elements().getFirst().sejour().orElseThrow();
        assertThat(sejour.periode().dureeJours()).isEqualTo(3);
        assertThat(sejour.lieu().uniteId()).isEmpty();
        assertThat(page.elements().get(1).sejour()).isEmpty();
    }

    @Test
    void doitEcarterLesMembresDontLeSejourEstHorsDeLaPorteeOuInconnuPourUnUtilisateurRestreint() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.personnelle());
        UUID visible = admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.AUCUNE);
        UUID cache = atelier.admettre(chirurgie.id(), chirurgie.installationId(), "2026-11-10T09:00", AtelierListes.Clinique.AUCUNE);
        atelier.depots.ajouter(entree(liste, visible, false, null));
        atelier.depots.ajouter(entree(liste, cache, false, null));
        atelier.depots.ajouter(entree(liste, atelier.usagerSansSejour(), false, null));
        atelier.restreindreA(medecine.installationId());

        // Act
        Page<UsagerListeVue> page = consulter(liste, CriteresListeTravail.PAR_DEFAUT, new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(UsagerListeVue::patientId).containsExactly(visible);
    }

    @Test
    void doitNeLireNiSejourNiAlerteDesModulesDesactives() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.unite(medecine.id()));
        UUID present = admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.AUCUNE);
        atelier.alerter(present, 1);
        atelier.depots.ajouter(entree(liste, present, false, null));
        atelier.inactifs.add("parcours");
        atelier.inactifs.add("decision");

        // Act
        Page<UsagerListeVue> page = consulter(liste, CriteresListeTravail.PAR_DEFAUT, new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).singleElement().satisfies(usager -> {
            assertThat(usager.origine()).isEqualTo("AJOUTE");
            assertThat(usager.sejour()).isEmpty();
            assertThat(usager.alertes()).isEqualTo(UsagerListeVue.AlertesVue.AUCUNE);
        });
    }

    @Test
    void doitRefuserUneListeTropVolumineuse() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.unite(medecine.id()));
        IntStream.rangeClosed(0, 500).forEach(rang -> admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.AUCUNE));
        ConsulterListeTravailRequete requete = new ConsulterListeTravailRequete(atelier.locataire, liste.id(),
                CriteresListeTravail.PAR_DEFAUT, new Pagination(1, 20));

        // Act & Assert
        assertThatThrownBy(() -> consultation.traiter(requete)).isInstanceOf(ListeTropVolumineuse.class);
    }

    @Test
    void doitExporterTousLesUsagersAuFormatDemande() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.unite(medecine.id()));
        IntStream.range(0, 3).forEach(rang -> admettreEnMedecine("2026-11-10T09:00", AtelierListes.Clinique.AUCUNE));
        List<List<UsagerListeVue>> exportes = new ArrayList<>();
        ExporterListeTravailGestionnaire export = new ExporterListeTravailGestionnaire(atelier.portee, atelier.composition,
                atelier.responsables, List.of(format(exportes)));

        // Act
        FichierListeVue fichier = export.traiter(new ExporterListeTravailRequete(atelier.locataire, liste.id(),
                CriteresListeTravail.PAR_DEFAUT, "xlsx"));

        // Assert
        assertThat(fichier.nom()).isEqualTo("liste-de-travail-" + liste.id().valeur());
        assertThat(fichier.format()).isEqualTo("xlsx");
        assertThat(fichier.contenu()).containsExactly(1, 2, 3);
        assertThat(exportes).singleElement().satisfies(usagers -> assertThat(usagers).hasSize(3));
    }

    @Test
    void doitRefuserUnFormatDExportInconnuEnNommantLeChamp() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.personnelle());
        ExporterListeTravailGestionnaire export = new ExporterListeTravailGestionnaire(atelier.portee, atelier.composition,
                atelier.responsables, List.of(format(new ArrayList<>())));
        ExporterListeTravailRequete requete = new ExporterListeTravailRequete(atelier.locataire, liste.id(),
                CriteresListeTravail.PAR_DEFAUT, "pdf");

        // Act & Assert
        assertThatThrownBy(() -> export.traiter(requete)).isInstanceOfSatisfying(ValidationEchouee.class, refus ->
                assertThat(refus.erreurs().getFirst().champ()).isEqualTo("format"));
    }

    @Test
    void doitRendreLeResponsableSansNomQuandAucunCompteNePorteSonSujet() {
        // Arrange
        ListeTravail liste = enregistrer(PorteeListe.personnelle());
        UUID usager = atelier.usagerSansSejour();
        atelier.depots.ajouter(entree(liste, usager, false, null));
        atelier.depots.ajouter(suivi(atelier.locataire, usager, COLLEGUE));

        // Act
        Page<UsagerListeVue> page = consulter(liste, CriteresListeTravail.PAR_DEFAUT, new Pagination(1, 20));

        // Assert
        assertThat(page.elements().getFirst().suivi()).map(UsagerListeVue.SuiviVue::responsable).contains(Optional.empty());
    }

    private ListeTravail enregistrer(PorteeListe portee) {
        ListeTravail liste = liste(atelier.locataire, "Liste " + UUID.randomUUID(), portee);
        atelier.depots.ajouter(liste);
        return liste;
    }

    private UUID admettreEnMedecine(String admission, AtelierListes.Clinique clinique) {
        return atelier.admettre(medecine.id(), medecine.installationId(), admission, clinique);
    }

    private Page<UsagerListeVue> consulter(ListeTravail liste, CriteresListeTravail criteres, Pagination pagination) {
        return consultation.traiter(new ConsulterListeTravailRequete(atelier.locataire, liste.id(), criteres, pagination));
    }

    private static ExportListeTravail format(List<List<UsagerListeVue>> exportes) {
        return new ExportListeTravail() {
            @Override
            public String format() {
                return "xlsx";
            }

            @Override
            public byte[] produire(String nomListe, List<UsagerListeVue> usagers) {
                exportes.add(usagers);
                return new byte[] {1, 2, 3};
            }
        };
    }
}
