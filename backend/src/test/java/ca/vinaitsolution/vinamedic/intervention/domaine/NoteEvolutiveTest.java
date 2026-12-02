package ca.vinaitsolution.vinamedic.intervention.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteJournalisee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleInactif;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteComplete;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteDejaSignee;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ContenuNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CorpsModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DonneesRendu;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EtatNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.LibellesModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.SignatureNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VariableNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VerificationNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VersionNote;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Modèle et note évolutive (VM-13, EF-14, EF-15) : rendu, versions en ajout seul, signature d'une version, vérification. */
class NoteEvolutiveTest {

    private static final Instant MAINTENANT = Instant.parse("2026-06-15T14:00:00Z");
    private static final Acteur PHARMACIENNE = new Acteur("pharmacienne");
    private static final Acteur MEDECIN = new Acteur("medecin");
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Scelle SCELLE = new Scelle("b".repeat(64), "c2NlYXU=", "Ed25519", "0123456789abcdef");

    private static ModeleNote.Definition definition(boolean estActif) {
        return new ModeleNote.Definition(new LibellesModele(Map.of("fr-CA", "Révision")), new CodeValeur("NOTE-ATB"),
                new CorpsModele("Intervention du {{date}} : {{type}} ({{resultat}})"), estActif);
    }

    private static ModeleNote modele(boolean estActif) {
        return ModeleNote.creer(new ModeleNote.Identite(new ModeleNoteId(UUID.randomUUID()), LOCATAIRE, new CodeModele("REVISION")),
                definition(estActif), PHARMACIENNE, MAINTENANT);
    }

    private static NoteEvolutive.Identite identite() {
        return new NoteEvolutive.Identite(new NoteId(UUID.randomUUID()), LOCATAIRE, new InterventionId(UUID.randomUUID()),
                new PatientRef(UUID.randomUUID()), new ModeleNoteId(UUID.randomUUID()), new CodeValeur("NOTE-ATB"));
    }

    private static NoteEvolutive generee() {
        return NoteEvolutive.generer(identite(), new ContenuNote("Texte initial"), PHARMACIENNE, MAINTENANT);
    }

    private static Modification modification(NoteEvolutive note, Acteur auteur, int minutes) {
        return new Modification(note.revision().version(), auteur, MAINTENANT.plusSeconds(60L * minutes));
    }

    private static NoteEvolutive signee() {
        NoteEvolutive note = generee();
        note.signer(SCELLE, PHARMACIENNE, modification(note, PHARMACIENNE, 1));
        return note;
    }

    @Test
    void doitRendreLeCorpsDUnModeleActifAvecLesDonneesDeLIntervention() {
        // Arrange
        ModeleNote modele = modele(true);

        // Act
        ContenuNote contenu = modele.rendre(new DonneesRendu(Map.of(VariableNote.DATE, "2026-06-15", VariableNote.TYPE, "Désescalade")));

        // Assert
        assertThat(contenu.valeur()).isEqualTo("Intervention du 2026-06-15 : Désescalade ()");
        assertThat(modele.versionChargee()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitRefuserDeRendreUnModeleDesactive() {
        // Arrange
        ModeleNote modele = modele(false);

        // Act & Assert
        assertThatThrownBy(() -> modele.rendre(new DonneesRendu(Map.of()))).isInstanceOf(ModeleInactif.class);
    }

    @Test
    void doitModifierUnModeleSurLaVersionLue() {
        // Arrange
        ModeleNote modele = modele(true);

        // Act
        modele.modifier(definition(false), new Modification(VersionAgregat.INITIALE, MEDECIN, MAINTENANT.plusSeconds(60)));

        // Assert
        assertThat(modele.definition().estActif()).isFalse();
        assertThat(modele.revision().version().numero()).isEqualTo(1);
        assertThat(modele.revision().auteur()).contains(MEDECIN);
        assertThat(modele.identite().code().valeur()).isEqualTo("REVISION");
    }

    @Test
    void doitRefuserDeModifierUnModeleSurUneVersionDepassee() {
        // Arrange
        ModeleNote modele = modele(true);

        // Act & Assert
        assertThatThrownBy(() -> modele.modifier(definition(false), new Modification(new VersionAgregat(3), MEDECIN, MAINTENANT)))
                .isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitGenererUneNoteBrouillonDontLaVersionUnEstAjoutee() {
        // Act
        NoteEvolutive note = generee();

        // Assert
        assertThat(note.etat()).isEqualTo(EtatNote.BROUILLON);
        assertThat(note.courante().no()).isEqualTo(1);
        assertThat(note.ajouts().versions()).hasSize(1);
        assertThat(note.ajouts().signatures()).isEmpty();
        assertThat(note.signatureCourante()).isEmpty();
        assertThat(note.evenements()).extracting(NoteJournalisee::nature).containsExactly(NoteJournalisee.GENEREE);
    }

    @Test
    void doitAjouterUneVersionALaModification() {
        // Arrange
        NoteEvolutive note = generee();

        // Act
        note.modifier(new ContenuNote("Texte revu"), modification(note, MEDECIN, 2));

        // Assert
        assertThat(note.versions()).extracting(VersionNote::no).containsExactly(1, 2);
        assertThat(note.courante().par()).isEqualTo(MEDECIN);
        assertThat(note.evenements()).extracting(NoteJournalisee::nature)
                .containsExactly(NoteJournalisee.GENEREE, NoteJournalisee.MODIFIEE);
    }

    @Test
    void doitRefuserUneModificationSansEffet() {
        // Arrange
        NoteEvolutive note = generee();

        // Act & Assert
        assertThatThrownBy(() -> note.modifier(new ContenuNote("Texte initial"), modification(note, MEDECIN, 2)))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneModificationSurUneVersionDepassee() {
        // Arrange
        NoteEvolutive note = generee();

        // Act & Assert
        assertThatThrownBy(() -> note.modifier(new ContenuNote("Autre"), new Modification(new VersionAgregat(9), MEDECIN, MAINTENANT)))
                .isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitRefuserUneVersionAuDelaDuMaximum() {
        // Arrange
        List<VersionNote> versions = IntStream.rangeClosed(1, NoteEvolutive.VERSIONS_MAXIMALES)
                .mapToObj(no -> new VersionNote(no, new ContenuNote("v" + no), PHARMACIENNE, MAINTENANT)).toList();
        NoteEvolutive note = new NoteEvolutive(identite(), new NoteEvolutive.Historique(versions, List.of()),
                Revision.initiale(PHARMACIENNE, MAINTENANT));

        // Act & Assert
        assertThatThrownBy(() -> note.modifier(new ContenuNote("une de trop"), modification(note, MEDECIN, 1)))
                .isInstanceOf(NoteComplete.class);
    }

    @Test
    void doitRefuserUneNoteSansVersion() {
        // Act & Assert
        assertThatThrownBy(() -> new NoteEvolutive(identite(), new NoteEvolutive.Historique(List.of(), List.of()),
                Revision.initiale(PHARMACIENNE, MAINTENANT))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitProduireLaFormeCanoniqueDeLaVersionCourante() {
        // Arrange
        NoteEvolutive note = generee();

        // Act
        String forme = note.aSigner(PHARMACIENNE, MAINTENANT);

        // Assert
        assertThat(forme).isEqualTo(note.identite().id().valeur() + "\n1\npharmacienne\n2026-06-15T14:00:00Z\nTexte initial");
    }

    @Test
    void doitSignerLaVersionCourante() {
        // Act
        NoteEvolutive note = signee();

        // Assert
        assertThat(note.etat()).isEqualTo(EtatNote.SIGNEE);
        assertThat(note.signatureCourante()).map(SignatureNote::version).contains(1);
        assertThat(note.evenements()).extracting(NoteJournalisee::nature)
                .containsExactly(NoteJournalisee.GENEREE, NoteJournalisee.SIGNEE);
    }

    @Test
    void doitRefuserDeSignerDeuxFoisLaMemeVersion() {
        // Arrange
        NoteEvolutive note = signee();

        // Act & Assert
        assertThatThrownBy(() -> note.aSigner(PHARMACIENNE, MAINTENANT)).isInstanceOf(NoteDejaSignee.class);
    }

    @Test
    void doitRefuserUneSecondeSignatureDeLaMemeVersion() {
        // Arrange
        NoteEvolutive note = signee();

        // Act & Assert
        assertThatThrownBy(() -> note.signer(SCELLE, MEDECIN, modification(note, MEDECIN, 3))).isInstanceOf(NoteDejaSignee.class);
    }

    @Test
    void doitRedevenirBrouillonApresUneModificationEnGardantLaSignatureDeSaVersion() {
        // Arrange
        NoteEvolutive note = signee();

        // Act
        note.modifier(new ContenuNote("Texte revu après signature"), modification(note, MEDECIN, 5));

        // Assert
        assertThat(note.etat()).isEqualTo(EtatNote.BROUILLON);
        assertThat(note.signatures()).extracting(SignatureNote::version).containsExactly(1);
        assertThat(note.signatureCourante()).isEmpty();
    }

    @Test
    void doitDireNonSigneeUneNoteJamaisSignee() {
        // Act
        VerificationNote verification = generee().verifier(signee -> true);

        // Assert
        assertThat(verification.statut()).isEqualTo(VerificationNote.Statut.NON_SIGNEE);
    }

    @Test
    void doitVerifierLaFormeCanoniqueDeLaVersionSigneeMemeApresUneModification() {
        // Arrange
        NoteEvolutive note = signee();
        note.modifier(new ContenuNote("Texte revu"), modification(note, MEDECIN, 5));

        // Act
        VerificationNote verification = note.verifier(signee -> signee.formeCanonique().endsWith("\nTexte initial")
                && signee.signature().version() == 1);

        // Assert
        assertThat(verification.statut()).isEqualTo(VerificationNote.Statut.INTACTE);
        assertThat(verification.signature()).map(SignatureNote::signataire).contains(PHARMACIENNE);
    }

    @Test
    void doitDireAltereeUneSignatureQueLeSceauNeConfirmePas() {
        // Arrange
        NoteEvolutive note = signee();

        // Act
        VerificationNote verification = note.verifier(signee -> false);

        // Assert
        assertThat(verification.statut()).isEqualTo(VerificationNote.Statut.ALTEREE);
    }

    @Test
    void doitNeRendreQueLesAjoutsDepuisLaReconstitution() {
        // Arrange
        NoteEvolutive lue = new NoteEvolutive(identite(), new NoteEvolutive.Historique(
                List.of(new VersionNote(1, new ContenuNote("v1"), PHARMACIENNE, MAINTENANT)),
                List.of(new SignatureNote(1, PHARMACIENNE, MAINTENANT, SCELLE))), new Revision(new VersionAgregat(1),
                Optional.of(PHARMACIENNE), MAINTENANT));

        // Act
        lue.modifier(new ContenuNote("v2"), modification(lue, MEDECIN, 1));

        // Assert
        assertThat(lue.ajouts().versions()).extracting(VersionNote::no).containsExactly(2);
        assertThat(lue.ajouts().signatures()).isEmpty();
        assertThat(lue.versionChargee().numero()).isEqualTo(1);
        assertThat(lue.evenements()).extracting(NoteJournalisee::nature).containsExactly(NoteJournalisee.MODIFIEE);
    }

    @Test
    void doitTaireLaFormeCanoniqueDansToString() {
        // Act
        NoteEvolutive.Signee signee = new NoteEvolutive.Signee("note\n1\nx\ninstant\nTexte clinique",
                new SignatureNote(1, PHARMACIENNE, MAINTENANT, SCELLE));

        // Assert
        assertThat(signee.toString()).doesNotContain("clinique").contains("version=1");
    }
}
