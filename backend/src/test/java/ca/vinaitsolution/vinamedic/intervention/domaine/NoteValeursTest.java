package ca.vinaitsolution.vinamedic.intervention.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteImprimee;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteJournalisee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleDejaExistant;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleInactif;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleNoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModelesComplets;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteComplete;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteDejaSignee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NotesCompletes;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ReauthentificationIndisponible;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.SignatureRefusee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.TypesDocumentsNonDesignes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ContenuNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CorpsModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DonneesRendu;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.LibellesModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.SignatureNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VariableNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VerificationNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VersionNote;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Objets valeur, exceptions et événements des notes évolutives (VM-13) : bornes, codes stables, aucun texte clinique en clair. */
class NoteValeursTest {

    private static final Instant MAINTENANT = Instant.parse("2026-06-15T14:00:00Z");
    private static final Acteur PHARMACIENNE = new Acteur("pharmacienne");
    private static final String EMPREINTE = "a".repeat(64);

    private static String champEtCode(Supplier<?> construction) {
        try {
            construction.get();
            return "aucune erreur";
        } catch (ValidationEchouee erreur) {
            return erreur.erreurs().getFirst().champ() + ":" + erreur.erreurs().getFirst().code();
        }
    }

    @Test
    void doitAdmettreUnCodeDeModeleAuMotif() {
        // Act
        CodeModele code = new CodeModele("REVISION-ATB.2");

        // Assert
        assertThat(code.valeur()).isEqualTo("REVISION-ATB.2");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "revision", "-A", "A12345678901234567890123456789012345678901"})
    void doitRefuserUnCodeDeModeleMalFormeSurSonChamp(String code) {
        // Act
        String erreur = champEtCode(() -> new CodeModele(code));

        // Assert
        assertThat(erreur).isEqualTo("code:" + CodeModele.INVALIDE);
    }

    @Test
    void doitGarderDesLibellesValidesEnCopieImmuable() {
        // Arrange
        Map<String, String> saisis = new HashMap<>(Map.of("fr-CA", "Révision", "en-CA", "Review"));

        // Act
        LibellesModele libelles = new LibellesModele(saisis);

        // Assert
        saisis.clear();
        assertThat(libelles.parLangue()).containsEntry("fr-CA", "Révision").containsEntry("en-CA", "Review");
    }

    @Test
    void doitRefuserDesLibellesAbsents() {
        // Act
        String erreur = champEtCode(() -> new LibellesModele(null));

        // Assert
        assertThat(erreur).isEqualTo("libelles:" + LibellesModele.INVALIDES);
    }

    @Test
    void doitExigerLeLibelleFrancais() {
        // Act
        String erreur = champEtCode(() -> new LibellesModele(Map.of("en-CA", "Review")));

        // Assert
        assertThat(erreur).isEqualTo("libelles:" + LibellesModele.INVALIDES);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void doitRefuserUnLibelleFrancaisVide(String libelle) {
        // Act
        String erreur = champEtCode(() -> new LibellesModele(Map.of("fr-CA", libelle)));

        // Assert
        assertThat(erreur).isEqualTo("libelles:" + LibellesModele.INVALIDES);
    }

    @Test
    void doitRefuserUnLibelleTropLongDansUneAutreLangue() {
        // Act
        String erreur = champEtCode(() -> new LibellesModele(Map.of("fr-CA", "Révision", "en-CA", "x".repeat(121))));

        // Assert
        assertThat(erreur).isEqualTo("libelles:" + LibellesModele.INVALIDES);
    }

    @Test
    void doitTrouverUneVariableParSonNom() {
        // Act
        Optional<VariableNote> variable = VariableNote.parNom("recommandation");

        // Assert
        assertThat(variable).contains(VariableNote.RECOMMANDATION);
        assertThat(VariableNote.parNom("inconnue")).isEmpty();
    }

    @Test
    void doitRendreUnCorpsEnRemplacantChaqueVariableParDuTexte() {
        // Arrange
        CorpsModele corps = new CorpsModele("Le {{date}} : {{type}}. Résultat : {{resultat}}. Coût : 5 $ {{recommandation}}");

        // Act
        String rendu = corps.rendre(Map.of(VariableNote.DATE, "2026-06-15", VariableNote.TYPE, "Désescalade",
                VariableNote.RECOMMANDATION, "Voir $1 \\ {{type}}"));

        // Assert
        assertThat(rendu).isEqualTo("Le 2026-06-15 : Désescalade. Résultat : . Coût : 5 $ Voir $1 \\ {{type}}");
        assertThat(corps.toString()).doesNotContain("Désescalade").contains("caractères");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void doitRefuserUnCorpsVide(String saisi) {
        // Act
        String erreur = champEtCode(() -> new CorpsModele(saisi));

        // Assert
        assertThat(erreur).isEqualTo("corps:" + CorpsModele.INVALIDE);
    }

    @Test
    void doitRefuserUnCorpsTropLong() {
        // Act
        String erreur = champEtCode(() -> new CorpsModele("x".repeat(CorpsModele.LONGUEUR_MAXIMALE + 1)));

        // Assert
        assertThat(erreur).isEqualTo("corps:" + CorpsModele.INVALIDE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bonjour {{patient}}", "{{}}", "{{ type }}"})
    void doitRefuserUneVariableInconnueALEnregistrement(String saisi) {
        // Act
        String erreur = champEtCode(() -> new CorpsModele(saisi));

        // Assert
        assertThat(erreur).isEqualTo("corps:" + CorpsModele.VARIABLE_INCONNUE);
    }

    @Test
    void doitGarderUnContenuSansLeLivrerDansToString() {
        // Act
        ContenuNote contenu = new ContenuNote("Passer à la ceftriaxone");

        // Assert
        assertThat(contenu.valeur()).isEqualTo("Passer à la ceftriaxone");
        assertThat(contenu.toString()).doesNotContain("ceftriaxone").contains("23");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void doitRefuserUnContenuVide(String saisi) {
        // Act
        String erreur = champEtCode(() -> new ContenuNote(saisi));

        // Assert
        assertThat(erreur).isEqualTo("contenu:" + ContenuNote.INVALIDE);
    }

    @Test
    void doitRefuserUnContenuTropLong() {
        // Act
        String erreur = champEtCode(() -> new ContenuNote("x".repeat(ContenuNote.LONGUEUR_MAXIMALE + 1)));

        // Assert
        assertThat(erreur).isEqualTo("contenu:" + ContenuNote.INVALIDE);
    }

    @Test
    void doitRefuserUneVersionDeRangNul() {
        // Act & Assert
        assertThatThrownBy(() -> new VersionNote(0, new ContenuNote("x"), PHARMACIENNE, MAINTENANT))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitAdmettreUneVersionDeRangUn() {
        // Act
        VersionNote version = new VersionNote(1, new ContenuNote("x"), PHARMACIENNE, MAINTENANT);

        // Assert
        assertThat(version.no()).isEqualTo(1);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"abc", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"})
    void doitRefuserUneEmpreinteMalFormee(String empreinte) {
        // Act & Assert
        assertThatThrownBy(() -> new Scelle(empreinte, "c2NlYXU=", "Ed25519", "0123456789abcdef"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserUneSignatureDeVersionNulle() {
        // Act & Assert
        assertThatThrownBy(() -> new SignatureNote(0, PHARMACIENNE, MAINTENANT, scelle())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitAdmettreUneVerificationCoherente() {
        // Act
        VerificationNote intacte = new VerificationNote(VerificationNote.Statut.INTACTE,
                Optional.of(new SignatureNote(1, PHARMACIENNE, MAINTENANT, scelle())));

        // Assert
        assertThat(intacte.signature()).isPresent();
        assertThat(new VerificationNote(VerificationNote.Statut.NON_SIGNEE, Optional.empty()).signature()).isEmpty();
    }

    @Test
    void doitRefuserUneVerificationSansSignatureQuiSeDiraitIntacte() {
        // Act & Assert
        assertThatThrownBy(() -> new VerificationNote(VerificationNote.Statut.INTACTE, Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserUneVerificationNonSigneeAvecSignature() {
        // Act & Assert
        assertThatThrownBy(() -> new VerificationNote(VerificationNote.Statut.NON_SIGNEE,
                Optional.of(new SignatureNote(1, PHARMACIENNE, MAINTENANT, scelle())))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitTaireLesValeursDeRendu() {
        // Act
        DonneesRendu donnees = new DonneesRendu(Map.of(VariableNote.RECOMMANDATION, "ceftriaxone"));

        // Assert
        assertThat(donnees.toString()).doesNotContain("ceftriaxone").contains("RECOMMANDATION");
        assertThat(ParametresNotes.AUCUN.typeAssuranceMaladie()).isEmpty();
    }

    @Test
    void doitPorterDesCodesStablesDansChaqueException() {
        // Act
        Map<String, String> codes = Map.ofEntries(Map.entry(new NoteIntrouvable().code(), NoteIntrouvable.CODE),
                Map.entry(new ModeleNoteIntrouvable().code(), ModeleNoteIntrouvable.CODE),
                Map.entry(new ModeleInactif().code(), ModeleInactif.CODE),
                Map.entry(new ModeleDejaExistant().code(), ModeleDejaExistant.CODE),
                Map.entry(new ModelesComplets().code(), ModelesComplets.CODE),
                Map.entry(new NoteDejaSignee().code(), NoteDejaSignee.CODE),
                Map.entry(new NoteComplete().code(), NoteComplete.CODE),
                Map.entry(new NotesCompletes().code(), NotesCompletes.CODE),
                Map.entry(new ReauthentificationIndisponible().code(), ReauthentificationIndisponible.CODE),
                Map.entry(new SignatureRefusee().code(), SignatureRefusee.CODE),
                Map.entry(new TypesDocumentsNonDesignes().code(), TypesDocumentsNonDesignes.CODE));

        // Assert
        assertThat(codes).hasSize(11).allSatisfy((obtenu, attendu) -> assertThat(obtenu).isEqualTo(attendu).startsWith("intervention."));
    }

    @Test
    void doitPublierDesEvenementsEnTypesNeutres() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID note = UUID.randomUUID();
        UUID patient = UUID.randomUUID();

        NoteImprimee impression = new NoteImprimee(locataire, PHARMACIENNE, note, patient);

        // Act
        NoteJournalisee journal = new NoteJournalisee(locataire, PHARMACIENNE, note, patient, NoteJournalisee.SIGNEE);

        // Assert
        assertThat(journal.nature()).isEqualTo("SIGNEE");
        assertThat(impression.note()).isEqualTo(note);
        assertThat(new NoteId(note).valeur()).isEqualTo(new ModeleNoteId(note).valeur());
    }

    private static Scelle scelle() {
        return new Scelle(EMPREINTE, "c2NlYXU=", "Ed25519", "0123456789abcdef");
    }
}
