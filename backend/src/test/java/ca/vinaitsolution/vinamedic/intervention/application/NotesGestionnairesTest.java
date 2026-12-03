package ca.vinaitsolution.vinamedic.intervention.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.identite.doublure.AnnuaireAuteursMemoire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.CreerModeleNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirParametresNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.GenererNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ImprimerNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ModifierModeleNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ModifierNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.SignerNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.CreerModeleNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirParametresNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.GenererNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ImprimerNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ModifierModeleNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ModifierNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.SignerNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.port.ScellementNotes;
import ca.vinaitsolution.vinamedic.intervention.application.requete.LireNoteRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerNotesRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireParametresNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerModelesNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.VerifierNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.service.AssemblageNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.service.DepotsNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.Habillage;
import ca.vinaitsolution.vinamedic.intervention.application.service.HabillageNotes;
import ca.vinaitsolution.vinamedic.intervention.application.validator.ModeleNoteValidator;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentNoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ModeleNoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.VerificationNoteVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteImprimee;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteJournalisee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleInactif;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleNoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ReauthentificationIndisponible;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.SignatureRefusee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.TypesDocumentsNonDesignes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EtatNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.doublure.DepotsMemoire;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionsMemoire;
import ca.vinaitsolution.vinamedic.intervention.doublure.NotesMemoire;
import ca.vinaitsolution.vinamedic.intervention.doublure.VoisinsIntervention;
import ca.vinaitsolution.vinamedic.intervention.doublure.VoisinsNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesSignatureNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.MagasinCertificats;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementCertificatAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementEd25519Adaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementParStrategieAdaptateur;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique.MEDECIN;
import static ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique.PHARMACIENNE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Gestionnaires des notes évolutives (VM-13, EF-14 à EF-16) sur doublures : modèles, génération, versions, signature, impression. */
class NotesGestionnairesTest {

    private static final Instant MAINTENANT = Instant.parse("2026-06-15T18:30:00Z");
    private static final ZoneId FUSEAU = ZoneId.of("America/Toronto");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final NotesMemoire notes = new NotesMemoire();
    private final InterventionsMemoire interventions = new InterventionsMemoire();
    private final VoisinsIntervention.Catalogues catalogues = new VoisinsIntervention.Catalogues();
    private final VoisinsIntervention.Publications publications = new VoisinsIntervention.Publications();
    private final AnnuaireAuteursMemoire annuaire = new AnnuaireAuteursMemoire();
    private final VoisinsNotes.Types types = new VoisinsNotes.Types();
    private final VoisinsNotes.Identite identite = new VoisinsNotes.Identite();
    private final VoisinsNotes.Admissions admissions = new VoisinsNotes.Admissions();
    private final VoisinsNotes.Patients patients = new VoisinsNotes.Patients();
    private final VoisinsNotes.Rendu rendu = new VoisinsNotes.Rendu();
    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final ScellementEd25519Adaptateur scellement = ScellementEd25519Adaptateur.depuis(new ProprietesSignatureNotes("", List.of()));
    private final ModeleNoteValidator validateur = new ModeleNoteValidator(types);
    private final EcrituresNotes ecritures = new EcrituresNotes(notes, publications, horloge, new VoisinsIntervention.Unite());
    private final HabillageNotes habillageNotes = new HabillageNotes(annuaire);
    private final CreerModeleNoteGestionnaire creation = new CreerModeleNoteGestionnaire(validateur, notes, UUID::randomUUID, horloge);
    private final ModifierModeleNoteGestionnaire modificationModele = new ModifierModeleNoteGestionnaire(validateur, notes, horloge);
    private final GenererNoteGestionnaire generation = new GenererNoteGestionnaire(new GenererNoteGestionnaire.Lectures(
            interventions.lecture(), new Habillage(catalogues, annuaire), notes), ecritures, UUID::randomUUID);
    private final ModifierNoteGestionnaire modification = new ModifierNoteGestionnaire(ecritures);
    private final DepotsMemoire depots = new DepotsMemoire();
    private final ScellementNotes scellementNotes = aiguilleur(scellement);
    private final SignerNoteGestionnaire signature = new SignerNoteGestionnaire(ecritures, identite, scellementNotes, new DepotsNotes(ecritures,
            notes, depots, new DepotsNotes.Services(UUID::randomUUID, new VoisinsIntervention.Unite())));
    private final AssemblageNotePdf assemblage = new AssemblageNotePdf(new AssemblageNotePdf.Sources(interventions.lecture(), admissions,
            patients), new AssemblageNotePdf.Notes(notes, types, habillageNotes), new AssemblageNotePdf.Edition(rendu, (tenant, pdf) -> pdf, horloge, FUSEAU));
    private final ImprimerNoteGestionnaire impression = new ImprimerNoteGestionnaire(ecritures, publications, assemblage);
    private final Intervention intervention = InterventionFabrique.consignee(locataire);

    NotesGestionnairesTest() {
        types.designer(locataire);
        catalogues.designer(locataire);
        interventions.ajouter(intervention);
        annuaire.inscrire(locataire, PHARMACIENNE.sujet(), "Léa Roy");
    }

    /** Scellement par la plateforme (le tenant d'essai ne signe pas par un certificat d'établissement). */
    private ScellementNotes aiguilleur(ScellementEd25519Adaptateur plateforme) {
        return new ScellementParStrategieAdaptateur(List.of(plateforme, new ScellementCertificatAdaptateur(MagasinCertificats.lire(""), horloge)),
                notes);
    }

    private static CreerModeleNoteCommande.SaisieModele saisie(String typeDocument, boolean estActif) {
        return new CreerModeleNoteCommande.SaisieModele(Map.of("fr-CA", "Révision"), typeDocument,
                "Le {{date}} : {{type}}. {{recommandation}} ({{resultat}})", estActif);
    }

    private ModeleNoteId modele(boolean estActif) {
        return creation.traiter(new CreerModeleNoteCommande(locataire, "REVISION-" + UUID.randomUUID().toString().substring(0, 4)
                .toUpperCase(), saisie("NOTE-ATB", estActif), PHARMACIENNE)).id();
    }

    private NoteId generee() {
        return generation.traiter(new GenererNoteCommande(locataire, intervention.id(), modele(true).valeur().toString(), "fr-CA",
                PHARMACIENNE)).id();
    }

    private SignerNoteCommande signer(NoteId note, String methode, String motDePasse) {
        long version = notes.parId(locataire, note).orElseThrow().revision().version().numero();
        return new SignerNoteCommande(locataire, note, new SignerNoteCommande.Preuve(methode, motDePasse, Optional.of("10.0.0.5")),
                new VersionAgregat(version), PHARMACIENNE);
    }

    @Test
    void doitCreerUnModeleListeParLeTenant() {
        // Act
        CreerModeleNoteGestionnaire.Cree cree = creation.traiter(new CreerModeleNoteCommande(locataire, "REVISION",
                saisie("NOTE-ATB", true), PHARMACIENNE));

        // Assert
        assertThat(cree.version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(new ListerModelesNotesGestionnaire(notes.lectureModeles()).traiter(locataire)).extracting(ModeleNoteVue::code)
                .containsExactly("REVISION");
    }

    @Test
    void doitNommerToutesLesErreursDUnModeleEnUneFois() {
        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(new CreerModeleNoteCommande(locataire, "minuscules",
                new CreerModeleNoteCommande.SaisieModele(Map.of(), "RETIRE", "Bonjour {{patient}}", true), PHARMACIENNE)))
                .isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().stream().map(champ -> champ.champ()).toList())
                .isEqualTo(List.of("code", "libelles", "corps", "typeDocument"));
    }

    @Test
    void doitExigerLeCatalogueDesTypesDeDocument() {
        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(new CreerModeleNoteCommande(new LocataireId(UUID.randomUUID()), "REVISION",
                saisie("NOTE-ATB", true), PHARMACIENNE))).isInstanceOf(TypesDocumentsNonDesignes.class);
    }

    @Test
    void doitModifierUnModeleSurLaVersionLue() {
        // Arrange
        ModeleNoteId modele = modele(true);

        // Act
        VersionAgregat nouvelle = modificationModele.traiter(new ModifierModeleNoteCommande(locataire, modele, saisie("NOTE-ATB", false),
                VersionAgregat.INITIALE, MEDECIN));

        // Assert
        assertThat(nouvelle.numero()).isEqualTo(1);
        assertThat(notes.parId(locataire, modele)).hasValueSatisfying(relu -> assertThat(relu.definition().estActif()).isFalse());
    }

    @Test
    void doitRefuserLaModificationDUnModeleInconnu() {
        // Act & Assert
        assertThatThrownBy(() -> modificationModele.traiter(new ModifierModeleNoteCommande(locataire, new ModeleNoteId(UUID.randomUUID()),
                saisie("NOTE-ATB", true), VersionAgregat.INITIALE, MEDECIN))).isInstanceOf(ModeleNoteIntrouvable.class);
    }

    @Test
    void doitDesignerPuisRelireLeTypeImprimeCommeNam() {
        // Arrange
        UUID type = UUID.randomUUID();

        // Act
        new DefinirParametresNotesGestionnaire(notes).traiter(new DefinirParametresNotesCommande(locataire, Optional.of(type.toString())));

        // Assert
        assertThat(new LireParametresNotesGestionnaire(notes, tenant -> Optional.empty(), tenant -> Optional.empty()).traiter(locataire).typeAssuranceMaladie()).contains(type);
    }

    @Test
    void doitRefuserUnTypeDeNamMalForme() {
        // Act & Assert
        assertThatThrownBy(() -> new DefinirParametresNotesGestionnaire(notes).traiter(new DefinirParametresNotesCommande(locataire,
                Optional.of("pas-un-uuid")))).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().getFirst().champ()).isEqualTo("typeAssuranceMaladie");
    }

    @Test
    void doitGenererUneNoteDuModeleAvecLesLibellesDeLIntervention() {
        // Arrange
        ModeleNoteId modele = modele(true);

        // Act
        GenererNoteGestionnaire.Generee generee = generation.traiter(new GenererNoteCommande(locataire, intervention.id(),
                modele.valeur().toString(), "en-CA", PHARMACIENNE));

        // Assert
        NoteEvolutive note = notes.parId(locataire, generee.id()).orElseThrow();
        assertThat(note.courante().contenu().valeur()).isEqualTo("Le 2026-06-15 : Désescalade. Passer à la ceftriaxone ()");
        assertThat(note.identite().patient()).isEqualTo(intervention.identite().patient());
        assertThat(publications.evenements()).singleElement().isInstanceOf(NoteJournalisee.class);
    }

    @Test
    void doitRefuserUnModeleInconnuSurSonChamp() {
        // Act & Assert
        assertThatThrownBy(() -> generation.traiter(new GenererNoteCommande(locataire, intervention.id(), UUID.randomUUID().toString(),
                "fr-CA", PHARMACIENNE))).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().getFirst().champ()).isEqualTo("modeleId");
    }

    @Test
    void doitRefuserUnModeleMalForme() {
        // Act & Assert
        assertThatThrownBy(() -> generation.traiter(new GenererNoteCommande(locataire, intervention.id(), "pas-un-uuid", "fr-CA",
                PHARMACIENNE))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUnModeleAbsent() {
        // Act & Assert
        assertThatThrownBy(() -> generation.traiter(new GenererNoteCommande(locataire, intervention.id(), null, "fr-CA", PHARMACIENNE)))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserDeGenererPourUneInterventionInconnue() {
        // Act & Assert
        assertThatThrownBy(() -> generation.traiter(new GenererNoteCommande(locataire, new InterventionId(UUID.randomUUID()),
                modele(true).valeur().toString(), "fr-CA", PHARMACIENNE))).isInstanceOf(InterventionIntrouvable.class);
    }

    @Test
    void doitRefuserDeGenererDUnModeleDesactive() {
        // Arrange
        String modele = modele(false).valeur().toString();

        // Act & Assert
        assertThatThrownBy(() -> generation.traiter(new GenererNoteCommande(locataire, intervention.id(), modele, "fr-CA", PHARMACIENNE)))
                .isInstanceOf(ModeleInactif.class);
    }

    @Test
    void doitAjouterUneVersionALaNote() {
        // Arrange
        NoteId note = generee();

        // Act
        VersionAgregat nouvelle = modification.traiter(new ModifierNoteCommande(locataire, note, "Texte revu", VersionAgregat.INITIALE,
                MEDECIN));

        // Assert
        assertThat(nouvelle.numero()).isEqualTo(1);
        assertThat(notes.parId(locataire, note).orElseThrow().courante().contenu().valeur()).isEqualTo("Texte revu");
    }

    @Test
    void doitRefuserDeModifierUneNoteInconnue() {
        // Act & Assert
        assertThatThrownBy(() -> modification.traiter(new ModifierNoteCommande(locataire, new NoteId(UUID.randomUUID()), "x",
                VersionAgregat.INITIALE, MEDECIN))).isInstanceOf(NoteIntrouvable.class);
    }

    @Test
    void doitSignerApresUnePreuveDIdentiteConfirmee() {
        // Arrange
        NoteId note = generee();

        // Act
        signature.traiter(signer(note, "locale", "juste"));

        // Assert
        NoteEvolutive signee = notes.parId(locataire, note).orElseThrow();
        assertThat(signee.etat()).isEqualTo(EtatNote.SIGNEE);
        assertThat(signee.signatures().getFirst().scelle().cle()).isEqualTo(scellement.cleCourante());
        assertThat(identite.presentees()).singleElement().satisfies(preuve -> {
            assertThat(preuve.sujet()).isEqualTo("pharmacienne");
            assertThat(preuve.origine()).contains("10.0.0.5");
        });
    }

    @Test
    void doitRefuserLaSignatureSiLeMotDePasseEstFaux() {
        // Arrange
        NoteId note = generee();

        SignerNoteCommande faux = signer(note, "locale", "faux");

        // Act
        Throwable refus = catchThrowable(() -> signature.traiter(faux));

        // Assert
        assertThat(refus).isInstanceOf(SignatureRefusee.class);
        assertThat(notes.parId(locataire, note).orElseThrow().signatures()).isEmpty();
    }

    @Test
    void doitRefuserLaSignatureDUneSessionSansMotDePasse() {
        // Arrange
        NoteId note = generee();

        // Act & Assert
        assertThatThrownBy(() -> signature.traiter(signer(note, "externe", "juste"))).isInstanceOf(ReauthentificationIndisponible.class);
    }

    @Test
    void doitRefuserLaSignatureSurUneVersionDepassee() {
        // Arrange
        NoteId note = generee();
        SignerNoteCommande perimee = signer(note, "locale", "juste");
        modification.traiter(new ModifierNoteCommande(locataire, note, "Texte revu", VersionAgregat.INITIALE, MEDECIN));

        // Act & Assert
        assertThatThrownBy(() -> signature.traiter(perimee)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitVerifierIntacteUneNoteSignee() {
        // Arrange
        NoteId note = generee();
        signature.traiter(signer(note, "locale", "juste"));

        // Act
        Optional<VerificationNoteVue> verification = new VerifierNoteGestionnaire(notes, scellementNotes, habillageNotes)
                .traiter(new LireNoteRequete(locataire, note));

        // Assert
        assertThat(verification).hasValueSatisfying(vue -> {
            assertThat(vue.statut()).isEqualTo("INTACTE");
            assertThat(vue.signature()).map(signee -> signee.signataire().nomAffiche()).contains(Optional.of("Léa Roy"));
        });
    }

    @Test
    void doitDireAltereeUneSignatureDontLeSceauNeCorrespondPlus() {
        // Arrange
        NoteId note = generee();
        signature.traiter(signer(note, "locale", "juste"));
        ScellementEd25519Adaptateur autreCle = ScellementEd25519Adaptateur.depuis(new ProprietesSignatureNotes("", List.of()));

        // Act
        Optional<VerificationNoteVue> verification = new VerifierNoteGestionnaire(notes, aiguilleur(autreCle), habillageNotes)
                .traiter(new LireNoteRequete(locataire, note));

        // Assert
        assertThat(verification).map(VerificationNoteVue::statut).contains("ALTEREE");
    }

    @Test
    void doitNeRienVerifierPourUneNoteInconnue() {
        // Act
        Optional<VerificationNoteVue> verification = new VerifierNoteGestionnaire(notes, scellementNotes, habillageNotes)
                .traiter(new LireNoteRequete(locataire, new NoteId(UUID.randomUUID())));

        // Assert
        assertThat(verification).isEmpty();
    }

    @Test
    void doitListerLesNotesDeLIntervention() {
        // Arrange
        NoteId note = generee();

        // Act
        var liste = new ListerNotesGestionnaire(interventions.lecture(), notes.lectureNotes())
                .traiter(new ListerNotesRequete(locataire, intervention.id()));

        // Assert
        assertThat(liste).singleElement().satisfies(resume -> assertThat(resume.id()).isEqualTo(note.valeur()));
    }

    @Test
    void doitRefuserDeListerLesNotesDUneInterventionInconnue() {
        // Act & Assert
        assertThatThrownBy(() -> new ListerNotesGestionnaire(interventions.lecture(), notes.lectureNotes())
                .traiter(new ListerNotesRequete(locataire, new InterventionId(UUID.randomUUID())))).isInstanceOf(InterventionIntrouvable.class);
    }

    @Test
    void doitLireUneNoteAuteursNommes() {
        // Arrange
        NoteId note = generee();
        signature.traiter(signer(note, "locale", "juste"));

        // Act
        Optional<NoteVue> lue = new LireNoteGestionnaire(notes.lectureNotes(), habillageNotes).traiter(new LireNoteRequete(locataire, note));

        // Assert
        assertThat(lue).hasValueSatisfying(vue -> {
            assertThat(vue.versions()).singleElement().satisfies(version -> assertThat(version.par().nomAffiche()).contains("Léa Roy"));
            assertThat(vue.signatures()).singleElement().satisfies(signee -> assertThat(signee.signataire().nomAffiche()).contains("Léa Roy"));
        });
    }

    @Test
    void doitConsignerLImpressionAvantDeRendreLeContenuMinimal() {
        // Arrange
        NoteId note = generee();
        signature.traiter(signer(note, "locale", "juste"));
        UUID typeNam = UUID.randomUUID();
        notes.enregistrer(locataire, new ParametresNotes(Optional.of(typeNam)));
        admissions.admettre(intervention.identite().patient().valeur());
        patients.connaitre(intervention.identite().patient().valeur());

        // Act
        byte[] pdf = impression.traiter(new ImprimerNoteCommande(locataire, note, MEDECIN, "en-CA"));

        // Assert
        assertThat(pdf).startsWith('%', 'P');
        assertThat(publications.evenements()).last().isInstanceOf(NoteImprimee.class);
        assertThat(admissions.moments()).containsExactly(LocalDateTime.parse("2026-06-15T10:00"));
        assertThat(patients.typesDemandes()).containsExactly(Optional.of(typeNam.toString()));
        DocumentNoteVue document = rendu.documents().getFirst();
        assertThat(document.usager()).satisfies(usager -> {
            assertThat(usager.dossier()).contains("D-42");
            assertThat(usager.admission()).contains("V-123");
            assertThat(usager.assuranceMaladie()).contains("COTE40010199");
            assertThat(usager.sexe()).contains("Female");
        });
        assertThat(document.typeDocument()).isEqualTo(new DocumentNoteVue.TypeDocument("NOTE-ATB", "Stewardship note"));
        assertThat(document.signature()).hasValueSatisfying(signee -> {
            assertThat(signee.signataire()).isEqualTo("Léa Roy");
            assertThat(signee.version()).isEqualTo(1);
        });
        assertThat(document.edition()).isEqualTo(new DocumentNoteVue.Edition("en-CA", MAINTENANT, 1));
    }

    @Test
    void doitImprimerUnBrouillonSansAdmissionNiNamNiSexe() {
        // Arrange
        NoteId note = generee();
        patients.connaitre(intervention.identite().patient().valeur());

        // Act
        impression.traiter(new ImprimerNoteCommande(locataire, note, MEDECIN, "fr-CA"));

        // Assert
        DocumentNoteVue document = rendu.documents().getFirst();
        assertThat(document.signature()).isEmpty();
        assertThat(document.usager().admission()).isEmpty();
        assertThat(document.usager().dossier()).isEmpty();
        assertThat(document.usager().assuranceMaladie()).isEmpty();
        assertThat(document.typeDocument().libelle()).isEqualTo("Note d'antibiogouvernance");
    }

    @Test
    void doitRefuserDImprimerPourUnUsagerInconnuApresAvoirConsigne() {
        // Arrange
        NoteId note = generee();

        // Act
        Throwable refus = catchThrowable(() -> impression.traiter(new ImprimerNoteCommande(locataire, note, MEDECIN, "fr-CA")));

        // Assert
        assertThat(refus).isInstanceOf(NoteIntrouvable.class);
        assertThat(publications.evenements()).last().isInstanceOf(NoteImprimee.class);
        assertThat(rendu.documents()).isEmpty();
    }

    @Test
    void doitRefuserDImprimerUneNoteInconnueSansRienConsigner() {
        // Act
        Throwable refus = catchThrowable(() -> impression.traiter(new ImprimerNoteCommande(locataire, new NoteId(UUID.randomUUID()),
                MEDECIN, "fr-CA")));

        // Assert
        assertThat(refus).isInstanceOf(NoteIntrouvable.class);
        assertThat(publications.evenements()).isEmpty();
    }
}
