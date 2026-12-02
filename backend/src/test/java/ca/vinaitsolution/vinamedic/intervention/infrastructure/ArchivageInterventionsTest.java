package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ModeleNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.NoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ContenuNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique;
import ca.vinaitsolution.vinamedic.retention.application.port.ArchiveLecture;
import ca.vinaitsolution.vinamedic.retention.application.port.Archivage;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CA-8 : catégorie de rétention {@code INTERVENTIONS} (famille clinique, ADR 0052) sur PostgreSQL réel — l'intervention échue et
 * tout son historique sont copiés dans l'archive puis retirés, malgré l'ajout seul ; une intervention récente reste ; l'archive se
 * dispose ensuite.
 */
class ArchivageInterventionsTest extends IntegrationPostgres {

    private final UUID locataire = UUID.randomUUID();

    @Autowired
    private InterventionRepository interventions;

    @Autowired
    private Archivage archivage;

    @Autowired
    private ModeleNoteRepository modeles;

    @Autowired
    private NoteRepository notes;

    @Autowired
    private ArchiveLecture archive;

    @Test
    void doitArchiverLInterventionEchueAvecSonHistorique() {
        // Arrange
        Intervention echue = InterventionFabrique.consignee(new LocataireId(locataire));
        interventions.ajouter(echue);
        DonneesInterventionEssai donnees = new DonneesInterventionEssai(proprietaire(), locataire);

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "INTERVENTIONS", Instant.parse("2026-07-01T00:00:00Z"), 1000);

        // Assert
        assertThat(archivees).isEqualTo(1);
        assertThat(donnees.compter("intervention.intervention")).isZero();
        assertThat(donnees.compter("intervention.entree")).isZero();
        assertThat(archive.lister(new LocataireId(locataire), Optional.of("INTERVENTIONS"), new Pagination(1, 20)).elements())
                .singleElement().satisfies(document -> {
                    assertThat(document.famille()).isEqualTo("CLINIQUE");
                    assertThat(document.sourceId()).isEqualTo(echue.id().valeur());
                });
        assertThat(archivage.disposer(new LocataireId(locataire), "INTERVENTIONS", Instant.now().plusSeconds(60), 1000)).isEqualTo(1);
    }

    @Test
    void doitGarderLInterventionRecente() {
        // Arrange
        interventions.ajouter(InterventionFabrique.consignee(new LocataireId(locataire)));

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "INTERVENTIONS", Instant.parse("2026-01-01T00:00:00Z"), 1000);

        // Assert
        assertThat(archivees).isZero();
        assertThat(new DonneesInterventionEssai(proprietaire(), locataire).compter("intervention.entree")).isEqualTo(1);
    }

    @Test
    void doitArchiverLesNotesSigneesAvecLeurIntervention() {
        // Arrange
        LocataireId tenant = new LocataireId(locataire);
        Intervention echue = InterventionFabrique.consignee(tenant);
        interventions.ajouter(echue);
        ModeleNote modele = NotesFabrique.modele(tenant, "ARCHIVE");
        modeles.ajouter(modele);
        NoteEvolutive note = NotesFabrique.note(tenant, new NotesFabrique.Cible(echue.id(), echue.identite().patient(),
                modele.identite().id()), 1);
        notes.ajouter(note);
        NoteEvolutive chargee = notes.parId(tenant, note.identite().id()).orElseThrow();
        chargee.signer(NotesFabrique.SCELLE, NotesFabrique.PHARMACIENNE, NotesFabrique.modification(chargee, NotesFabrique.PHARMACIENNE, 1));
        notes.enregistrer(chargee);
        DonneesInterventionEssai donnees = new DonneesInterventionEssai(proprietaire(), locataire);

        // Act
        int archivees = archivage.archiver(tenant, "INTERVENTIONS", Instant.parse("2026-07-01T00:00:00Z"), 1000);

        // Assert
        assertThat(archivees).isEqualTo(1);
        assertThat(donnees.compter("intervention.note")).isZero();
        assertThat(donnees.compter("intervention.version_note")).isZero();
        assertThat(donnees.compter("intervention.signature_note")).isZero();
        String contenu = proprietaire().sql("SELECT contenu::text FROM archive.document WHERE locataire_id = ? AND categorie = 'INTERVENTIONS'")
                .param(locataire).query(String.class).single();
        assertThat(contenu).contains("\"notes\"", "Texte initial", NotesFabrique.SCELLE.empreinte());
    }

    @Test
    void doitGarderUneInterventionDontUneNoteEstRecente() {
        // Arrange
        LocataireId tenant = new LocataireId(locataire);
        Intervention echue = InterventionFabrique.consignee(tenant);
        interventions.ajouter(echue);
        ModeleNote modele = NotesFabrique.modele(tenant, "RECENTE");
        modeles.ajouter(modele);
        notes.ajouter(NoteEvolutive.generer(new NoteEvolutive.Identite(new NoteId(UUID.randomUUID()), tenant, echue.id(),
                echue.identite().patient(), modele.identite().id(), NotesFabrique.NOTE_ATB), new ContenuNote("Récente"),
                NotesFabrique.PHARMACIENNE, Instant.parse("2026-08-01T00:00:00Z")));

        // Act
        int archivees = archivage.archiver(tenant, "INTERVENTIONS", Instant.parse("2026-07-01T00:00:00Z"), 1000);

        // Assert
        assertThat(archivees).isZero();
        assertThat(new DonneesInterventionEssai(proprietaire(), locataire).compter("intervention.note")).isEqualTo(1);
    }
}
