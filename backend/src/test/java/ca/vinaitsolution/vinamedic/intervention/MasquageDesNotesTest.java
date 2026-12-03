package ca.vinaitsolution.vinamedic.intervention;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.api.dto.ModificationNoteDemande;
import ca.vinaitsolution.vinamedic.intervention.api.dto.SignatureNoteDemande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.CreerModeleNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ModifierNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.SignerNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.service.AssemblageNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.vue.AuteurVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentNoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.VersionNoteJpa;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Règles 11 et 12 (VM-13, ADR 0054) : ni mot de passe ressaisi, ni texte de note, ni renseignement de l'usager dans un
 * {@code toString()} — ce qui finirait dans un journal par une trace ou un message d'erreur.
 */
class MasquageDesNotesTest {

    private static final String SECRET = "Secret-Pharm-2026!";
    private static final String TEXTE = "Gisèle Tremblay, 78 ans, sepsis urinaire";
    private static final Instant LE = Instant.parse("2026-11-03T13:00:00Z");

    private static DocumentNoteVue.Usager usager() {
        return new DocumentNoteVue.Usager(Optional.of("D-778899"), Optional.of("A-112233"), Optional.of("TREG48530215"), "Tremblay",
                "Gisèle", LocalDate.parse("1948-03-02"), Optional.of("F"));
    }

    static Stream<Arguments> objets() {
        NoteId note = new NoteId(UUID.randomUUID());
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        return Stream.of(
                Arguments.of(new SignatureNoteDemande(SECRET), SECRET),
                Arguments.of(new ModificationNoteDemande(TEXTE), TEXTE),
                Arguments.of(new CreerModeleNoteCommande.SaisieModele(Map.of("fr-CA", "Révision"), "NOTE-ATB", TEXTE, true), TEXTE),
                Arguments.of(new ModifierNoteCommande(locataire, note, TEXTE, new VersionAgregat(0), new Acteur("pharm")), TEXTE),
                Arguments.of(new SignerNoteCommande.Preuve("LOCALE", SECRET, Optional.of("10.1.2.3")), SECRET),
                Arguments.of(new NoteVue.VersionVue(1, TEXTE, new AuteurVue("pharm", Optional.empty()), LE), TEXTE),
                Arguments.of(usager(), "TREG48530215"),
                Arguments.of(new DocumentNoteVue(usager(), new DocumentNoteVue.TypeDocument("NOTE-ATB", "Note"), TEXTE, Optional.empty(),
                        new DocumentNoteVue.Edition("fr-CA", LE, 1)), TEXTE),
                Arguments.of(new AssemblageNotePdf.Produit(new DocumentNoteVue(usager(), new DocumentNoteVue.TypeDocument("NOTE-ATB", "Note"),
                        TEXTE, Optional.empty(), new DocumentNoteVue.Edition("fr-CA", LE, 1)), new byte[] {1}), TEXTE),
                Arguments.of(new VersionNoteJpa.Ligne(UUID.randomUUID(), UUID.randomUUID(), 1, TEXTE, "pharm", LE), TEXTE));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("objets")
    void doitTaireLeSecretOuLeRenseignementDeSante(Object objet, String sensible) {
        // Act
        String texte = objet.toString();

        // Assert
        assertThat(texte).doesNotContain(sensible).doesNotContain("Tremblay");
    }
}
