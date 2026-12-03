package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresDepots;
import ca.vinaitsolution.vinamedic.intervention.application.port.DepotNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.ModeleNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.NoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DepotVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ModeleNoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.DepotIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleDejaExistant;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleNoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModelesComplets;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NotesCompletes;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.DepotNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ModeleNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.NoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ContenuNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EtatNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.SignatureNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StatutDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VersionNote;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique.MEDECIN;
import static ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique.PHARMACIENNE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique.SCELLE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique.definition;
import static ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique.modele;
import static ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique.modification;
import static ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique.note;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat des ports des notes (VM-13), exécuté contre la doublure et contre Spring Data JPA / SQL sur PostgreSQL réel (LSP) : relue à
 * l'identique, code unique, bornes, écriture conditionnelle à la version chargée, versions et signatures ajoutées, isolement du tenant.
 */
public interface NotesContrat {

    ModeleNoteRepository modeles();

    NoteRepository notes();

    ParametresNotesRepository parametres();

    ModeleNoteLecture lectureModeles();

    NoteLecture lectureNotes();

    DepotNoteRepository depots();

    DepotNoteLecture lectureDepots();

    /** Une intervention du tenant à laquelle rattacher des notes, et son usager. */
    Rattachement intervention(LocataireId locataire);

    /** Intervention et usager existants. */
    record Rattachement(InterventionId intervention, PatientRef patient) {
    }

    private static LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    private NoteEvolutive noteAjoutee(LocataireId locataire, Rattachement rattachement, int minutes) {
        ModeleNote modele = modele(locataire, "M-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        modeles().ajouter(modele);
        NoteEvolutive note = note(locataire, new NotesFabrique.Cible(rattachement.intervention(), rattachement.patient(),
                modele.identite().id()), minutes);
        notes().ajouter(note);
        return note;
    }

    @Test
    default void doitRelireUnModeleEtLeListerParCode() {
        // Arrange
        LocataireId locataire = tenant();
        ModeleNote second = modele(locataire, "ZETA");
        ModeleNote premier = modele(locataire, "ALPHA");
        modeles().ajouter(second);
        modeles().ajouter(premier);

        // Act
        Optional<ModeleNote> relu = modeles().parId(locataire, premier.identite().id());

        // Assert
        assertThat(relu).hasValueSatisfying(modele -> {
            assertThat(modele.definition()).isEqualTo(premier.definition());
            assertThat(modele.revision().version()).isEqualTo(VersionAgregat.INITIALE);
            assertThat(modele.identite().code().valeur()).isEqualTo("ALPHA");
        });
        assertThat(lectureModeles().lister(locataire)).extracting(ModeleNoteVue::code).containsExactly("ALPHA", "ZETA");
        assertThat(lectureModeles().parId(locataire, premier.identite().id())).map(ModeleNoteVue::libelles)
                .hasValueSatisfying(libelles -> assertThat(libelles).containsEntry("en-CA", "Review"));
        assertThat(modeles().parId(tenant(), premier.identite().id())).isEmpty();
    }

    @Test
    default void doitRefuserUnSecondModeleDeMemeCode() {
        // Arrange
        LocataireId locataire = tenant();
        modeles().ajouter(modele(locataire, "DOUBLE"));

        // Act & Assert
        assertThatThrownBy(() -> modeles().ajouter(modele(locataire, "DOUBLE"))).isInstanceOf(ModeleDejaExistant.class);
    }

    @Test
    default void doitBornerLesModelesDuTenant() {
        // Arrange
        LocataireId locataire = tenant();
        IntStream.range(0, ModeleNote.MODELES_MAXIMAUX).forEach(rang -> modeles().ajouter(modele(locataire, "M" + rang)));

        // Act & Assert
        assertThatThrownBy(() -> modeles().ajouter(modele(locataire, "UN-DE-TROP"))).isInstanceOf(ModelesComplets.class);
    }

    @Test
    default void doitEnregistrerUnModeleSurLaVersionChargee() {
        // Arrange
        LocataireId locataire = tenant();
        ModeleNote modele = modele(locataire, "MODIFIE");
        modeles().ajouter(modele);
        ModeleNote charge = modeles().parId(locataire, modele.identite().id()).orElseThrow();
        ModeleNote concurrent = modeles().parId(locataire, modele.identite().id()).orElseThrow();
        charge.modifier(definition(false), new Modification(charge.revision().version(), MEDECIN, NotesFabrique.MAINTENANT));

        // Act
        modeles().enregistrer(charge);

        // Assert
        assertThat(modeles().parId(locataire, modele.identite().id())).hasValueSatisfying(relu -> {
            assertThat(relu.definition().estActif()).isFalse();
            assertThat(relu.revision().version().numero()).isEqualTo(1);
            assertThat(relu.revision().auteur()).contains(MEDECIN);
        });
        concurrent.modifier(definition(true), new Modification(concurrent.revision().version(), PHARMACIENNE, NotesFabrique.MAINTENANT));
        assertThatThrownBy(() -> modeles().enregistrer(concurrent)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    default void doitDireIntrouvableUnModeleJamaisAjoute() {
        // Arrange
        ModeleNote fantome = modele(tenant(), "FANTOME");
        fantome.modifier(definition(false), new Modification(VersionAgregat.INITIALE, MEDECIN, NotesFabrique.MAINTENANT));

        // Act & Assert
        assertThatThrownBy(() -> modeles().enregistrer(fantome)).isInstanceOf(ModeleNoteIntrouvable.class);
    }

    @Test
    default void doitRelireUneNoteEtLaResumerPourSonIntervention() {
        // Arrange
        LocataireId locataire = tenant();
        Rattachement rattachement = intervention(locataire);
        NoteEvolutive ancienne = noteAjoutee(locataire, rattachement, 1);
        NoteEvolutive recente = noteAjoutee(locataire, rattachement, 2);

        // Act
        List<NoteResumeVue> resumes = lectureNotes().parIntervention(locataire, rattachement.intervention());

        // Assert
        assertThat(resumes).extracting(NoteResumeVue::id).containsExactly(recente.identite().id().valeur(), ancienne.identite().id().valeur());
        assertThat(resumes.getFirst()).satisfies(resume -> {
            assertThat(resume.etat()).isEqualTo("BROUILLON");
            assertThat(resume.versionCourante()).isEqualTo(1);
            assertThat(resume.typeDocument()).isEqualTo("NOTE-ATB");
        });
        assertThat(notes().parId(locataire, recente.identite().id())).hasValueSatisfying(relue -> {
            assertThat(relue.versions()).isEqualTo(recente.versions());
            assertThat(relue.identite()).isEqualTo(recente.identite());
        });
        assertThat(lectureNotes().parIntervention(tenant(), rattachement.intervention())).isEmpty();
        assertThat(notes().parId(tenant(), recente.identite().id())).isEmpty();
    }

    @Test
    default void doitAjouterVersionsEtSignaturesSurLaVersionChargee() {
        // Arrange
        LocataireId locataire = tenant();
        NoteEvolutive ajoutee = noteAjoutee(locataire, intervention(locataire), 1);
        NoteEvolutive chargee = notes().parId(locataire, ajoutee.identite().id()).orElseThrow();
        chargee.signer(SCELLE, PHARMACIENNE, modification(chargee, PHARMACIENNE, 1));
        notes().enregistrer(chargee);
        NoteEvolutive signee = notes().parId(locataire, ajoutee.identite().id()).orElseThrow();
        signee.modifier(new ContenuNote("Texte revu"), modification(signee, MEDECIN, 2));

        // Act
        notes().enregistrer(signee);

        // Assert
        NoteEvolutive relue = notes().parId(locataire, ajoutee.identite().id()).orElseThrow();
        assertThat(relue.versions()).extracting(VersionNote::no).containsExactly(1, 2);
        assertThat(relue.signatures()).extracting(SignatureNote::version, SignatureNote::signataire)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(1, PHARMACIENNE));
        assertThat(relue.signatures().getFirst().scelle()).isEqualTo(SCELLE);
        assertThat(relue.etat()).isEqualTo(EtatNote.BROUILLON);
        assertThat(relue.revision().version().numero()).isEqualTo(2);
        assertThat(lectureNotes().parId(locataire, ajoutee.identite().id())).map(NoteVue::versions)
                .hasValueSatisfying(versions -> assertThat(versions).extracting(NoteVue.VersionVue::contenu)
                        .containsExactly("Texte initial", "Texte revu"));
    }

    @Test
    default void doitRefuserUneNoteEnregistreeSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = tenant();
        NoteEvolutive ajoutee = noteAjoutee(locataire, intervention(locataire), 1);
        NoteEvolutive premiere = notes().parId(locataire, ajoutee.identite().id()).orElseThrow();
        NoteEvolutive seconde = notes().parId(locataire, ajoutee.identite().id()).orElseThrow();
        premiere.modifier(new ContenuNote("Première"), modification(premiere, PHARMACIENNE, 1));
        notes().enregistrer(premiere);
        seconde.modifier(new ContenuNote("Seconde"), modification(seconde, MEDECIN, 2));

        // Act & Assert
        assertThatThrownBy(() -> notes().enregistrer(seconde)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    default void doitDireIntrouvableUneNoteJamaisAjoutee() {
        // Arrange
        LocataireId locataire = tenant();
        Rattachement rattachement = intervention(locataire);
        NoteEvolutive fantome = note(locataire, new NotesFabrique.Cible(rattachement.intervention(), rattachement.patient(),
                new ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId(UUID.randomUUID())), 1);

        // Act & Assert
        assertThatThrownBy(() -> notes().enregistrer(fantome)).isInstanceOf(NoteIntrouvable.class);
    }

    @Test
    default void doitBornerLesNotesDUneIntervention() {
        // Arrange
        LocataireId locataire = tenant();
        Rattachement rattachement = intervention(locataire);
        IntStream.range(0, NoteEvolutive.NOTES_PAR_INTERVENTION).forEach(rang -> noteAjoutee(locataire, rattachement, rang));

        // Act & Assert
        assertThatThrownBy(() -> noteAjoutee(locataire, rattachement, 99)).isInstanceOf(NotesCompletes.class);
    }

    @Test
    default void doitEnregistrerEtRelireLesParametresDuTenant() {
        // Arrange
        LocataireId locataire = tenant();
        UUID type = UUID.randomUUID();
        ParametresNotes avant = parametres().lire(locataire);

        // Act
        parametres().enregistrer(locataire, new ParametresNotes(Optional.of(type)));

        // Assert
        assertThat(avant).isEqualTo(ParametresNotes.AUCUN);
        assertThat(parametres().lire(locataire).typeAssuranceMaladie()).contains(type);
        parametres().enregistrer(locataire, ParametresNotes.AUCUN);
        assertThat(parametres().lire(locataire)).isEqualTo(ParametresNotes.AUCUN);
        assertThat(parametres().lire(tenant())).isEqualTo(ParametresNotes.AUCUN);
    }

    private DepotNote depot(NoteEvolutive note, int version, StrategieDepotDossier strategie, int secondes) {
        return DepotNote.creer(new DepotNote.Identite(new DepotId(UUID.randomUUID()), note.identite().locataire(), note.identite().id(),
                new DepotNote.Versions(version, version > 1 ? Optional.of(version - 1) : Optional.empty()), strategie,
                Instant.parse("2026-12-02T15:00:00Z").plusSeconds(secondes)));
    }

    @Test
    default void doitRelireUnDepotALIdentiqueEtLeTaireAUnAutreTenant() {
        // Arrange
        LocataireId locataire = tenant();
        NoteEvolutive note = noteAjoutee(locataire, intervention(locataire), 0);
        DepotNote depot = depot(note, 1, StrategieDepotDossier.HL7_MDM, 0);

        // Act
        depots().ajouter(depot);

        // Assert
        DepotNote relu = depots().charger(locataire, depot.identite().id());
        assertThat(relu.identite()).isEqualTo(depot.identite());
        assertThat(relu.suivi()).isEqualTo(DepotNote.Suivi.INITIAL);
        assertThatThrownBy(() -> depots().charger(tenant(), depot.identite().id())).isInstanceOf(DepotIntrouvable.class);
    }

    @Test
    default void doitMettreAJourLeSuiviEtRetrouverLeDernierDepotDUneNote() {
        // Arrange
        LocataireId locataire = tenant();
        NoteEvolutive note = noteAjoutee(locataire, intervention(locataire), 0);
        DepotNote original = depot(note, 1, StrategieDepotDossier.HL7_MDM, 0);
        DepotNote remplacement = depot(note, 2, StrategieDepotDossier.HL7_MDM, 10);
        depots().ajouter(original);
        depots().ajouter(remplacement);
        original.deposer("CTRL-1", Instant.parse("2026-12-02T15:05:00Z"));

        // Act
        depots().mettreAJour(original);

        // Assert
        assertThat(depots().charger(locataire, original.identite().id()).suivi()).isEqualTo(original.suivi());
        assertThat(depots().dernier(locataire, note.identite().id())).hasValueSatisfying(dernier ->
                assertThat(dernier.identite().versions().deposee()).isEqualTo(2));
        assertThat(depots().dernier(locataire, new NoteId(UUID.randomUUID()))).isEmpty();
        assertThatThrownBy(() -> depots().mettreAJour(depot(note, 3, StrategieDepotDossier.HL7_MDM, 0)))
                .isInstanceOf(DepotIntrouvable.class);
    }

    @Test
    default void doitProposerALEnvoiLesSeulsDepotsHl7EnAttenteLesPlusAnciensDAbord() {
        // Arrange
        LocataireId locataire = tenant();
        Rattachement rattachement = intervention(locataire);
        NoteEvolutive premiere = noteAjoutee(locataire, rattachement, 0);
        NoteEvolutive seconde = noteAjoutee(locataire, rattachement, 1);
        DepotNote recent = depot(premiere, 1, StrategieDepotDossier.HL7_MDM, 30);
        DepotNote ancien = depot(seconde, 1, StrategieDepotDossier.HL7_MDM, 10);
        DepotNote aRecuperer = depot(premiere, 2, StrategieDepotDossier.RECUPERATION, 5);
        DepotNote depose = depot(seconde, 2, StrategieDepotDossier.HL7_MDM, 1);
        List.of(recent, ancien, aRecuperer, depose).forEach(depots()::ajouter);
        depose.deposer("CTRL", Instant.parse("2026-12-02T15:05:00Z"));
        depots().mettreAJour(depose);

        // Act
        List<DepotNote> aEnvoyer = depots().aEnvoyer(locataire, 10);

        // Assert
        assertThat(aEnvoyer).extracting(depot -> depot.identite().id()).containsExactly(ancien.identite().id(), recent.identite().id());
        assertThat(depots().aEnvoyer(locataire, 1)).hasSize(1);
        assertThat(depots().aEnvoyer(tenant(), 10)).isEmpty();
    }

    @Test
    default void doitListerLesDepotsFiltresPagineesEtCeuxDUneNote() {
        // Arrange
        LocataireId locataire = tenant();
        NoteEvolutive note = noteAjoutee(locataire, intervention(locataire), 0);
        DepotNote premier = depot(note, 1, StrategieDepotDossier.RECUPERATION, 0);
        DepotNote second = depot(note, 2, StrategieDepotDossier.RECUPERATION, 10);
        depots().ajouter(second);
        depots().ajouter(premier);
        premier.accuser(Instant.parse("2026-12-02T15:05:00Z"));
        depots().mettreAJour(premier);

        // Act
        Page<DepotVue> enAttente = lectureDepots().lister(locataire, new CriteresDepots(Optional.of(StatutDepotDossier.EN_ATTENTE),
                Optional.of(StrategieDepotDossier.RECUPERATION)), new Pagination(1, 20));

        // Assert
        assertThat(enAttente.elements()).extracting(DepotVue::version).containsExactly(2);
        assertThat(enAttente.elements().getFirst().remplacee()).contains(1);
        assertThat(lectureDepots().lister(locataire, new CriteresDepots(Optional.empty(), Optional.empty()), new Pagination(2, 1)))
                .satisfies(page -> {
                    assertThat(page.total()).isEqualTo(2);
                    assertThat(page.elements()).extracting(DepotVue::version).containsExactly(2);
                });
        assertThat(lectureDepots().parNote(locataire, note.identite().id())).extracting(DepotVue::version, vue -> vue.etat().statut())
                .containsExactly(tuple(1, "DEPOSE"), tuple(2, "EN_ATTENTE"));
        assertThat(lectureDepots().parNote(tenant(), note.identite().id())).isEmpty();
    }

    @Test
    default void doitEnregistrerEtRelireLaStrategieDeDepotEtSaDestination() {
        // Arrange
        LocataireId locataire = tenant();
        ParametresNotes hl7 = new ParametresNotes(Optional.empty(), new ParametresNotes.Depot(StrategieDepotDossier.HL7_MDM,
                Optional.of(new DestinationMllp("moteur.cisss.qc.ca", 2575, true))));

        // Act
        parametres().enregistrer(locataire, hl7);

        // Assert
        assertThat(parametres().lire(locataire)).isEqualTo(hl7);
        ParametresNotes recuperation = new ParametresNotes(Optional.empty(), new ParametresNotes.Depot(StrategieDepotDossier.RECUPERATION,
                Optional.empty()));
        parametres().enregistrer(locataire, recuperation);
        assertThat(parametres().lire(locataire)).isEqualTo(recuperation);
    }
}
