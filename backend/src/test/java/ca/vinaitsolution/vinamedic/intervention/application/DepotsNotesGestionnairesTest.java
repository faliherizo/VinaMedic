package ca.vinaitsolution.vinamedic.intervention.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.identite.doublure.AnnuaireAuteursMemoire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.CreerModeleNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirDepotNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirParametresNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DeposerNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.GenererNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ModifierNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.OperationDepotCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.SignerNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.CreerModeleNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirDepotNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirParametresNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DeposerNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.GenererNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ModifierNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.RecupererDepotGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.RejouerDepotGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.SignerNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresDepots;
import ca.vinaitsolution.vinamedic.intervention.application.port.EnvoiDossierUsager;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerDepotsRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireParametresNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerDepotsGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.service.AssemblageNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.service.DepotsNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.Habillage;
import ca.vinaitsolution.vinamedic.intervention.application.service.HabillageNotes;
import ca.vinaitsolution.vinamedic.intervention.application.validator.ModeleNoteValidator;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DepotVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentDeposeVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteDeposee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.DepotNonRecuperable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StatutDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;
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
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.intervention.doublure.NotesFabrique.PHARMACIENNE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Dépôt des notes au dossier de l'usager (VM-13c, ADR 0060, R-1 à R-6) sur doublures : création à la signature (original, puis
 * remplacement), envoi HL7 et son accusé, récupération par le système de l'établissement, rejeu, stratégie du tenant.
 */
class DepotsNotesGestionnairesTest {

    private static final Instant MAINTENANT = Instant.parse("2026-06-15T18:30:00Z");
    private static final ZoneId FUSEAU = ZoneId.of("America/Toronto");
    private static final DestinationMllp MOTEUR = new DestinationMllp("moteur.cisss.qc.ca", 2575, true);
    private static final Acteur SYSTEME = new Acteur("compte-service-dci");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final NotesMemoire notes = new NotesMemoire();
    private final DepotsMemoire depots = new DepotsMemoire();
    private final InterventionsMemoire interventions = new InterventionsMemoire();
    private final VoisinsIntervention.Publications publications = new VoisinsIntervention.Publications();
    private final AnnuaireAuteursMemoire annuaire = new AnnuaireAuteursMemoire();
    private final VoisinsNotes.Types types = new VoisinsNotes.Types();
    private final VoisinsNotes.Patients patients = new VoisinsNotes.Patients();
    private final VoisinsNotes.Rendu rendu = new VoisinsNotes.Rendu();
    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final VoisinsIntervention.Unite unite = new VoisinsIntervention.Unite();
    private final EcrituresNotes ecritures = new EcrituresNotes(notes, publications, horloge, unite);
    private final AssemblageNotePdf assemblage = new AssemblageNotePdf(new AssemblageNotePdf.Sources(interventions.lecture(),
            new VoisinsNotes.Admissions(), patients), new AssemblageNotePdf.Notes(notes, types, new HabillageNotes(annuaire)),
            new AssemblageNotePdf.Edition(rendu, (tenant, pdf) -> pdf, horloge, FUSEAU));
    private final Envoi envoi = new Envoi();
    private final SignerNoteGestionnaire signature = new SignerNoteGestionnaire(ecritures, new VoisinsNotes.Identite(),
            new ScellementParStrategieAdaptateur(List.of(ScellementEd25519Adaptateur.depuis(new ProprietesSignatureNotes("", List.of())),
                    new ScellementCertificatAdaptateur(MagasinCertificats.lire(""), horloge)), notes), new DepotsNotes(ecritures, notes, depots,
            new DepotsNotes.Services(UUID::randomUUID, unite)));
    private final DeposerNotesGestionnaire depot = new DeposerNotesGestionnaire(depots, ecritures,
            new DeposerNotesGestionnaire.Envoi(notes, envoi, assemblage, publications));
    private final RecupererDepotGestionnaire recuperation = new RecupererDepotGestionnaire(depots, ecritures,
            new RecupererDepotGestionnaire.Edition(publications, assemblage, unite));
    private final DefinirDepotNotesGestionnaire strategie = new DefinirDepotNotesGestionnaire(notes);
    private final Intervention intervention = InterventionFabrique.consignee(locataire);

    /** Moteur d'interface simulé : les documents reçus, et l'accusé qu'il rend. */
    private static final class Envoi implements EnvoiDossierUsager {

        private final List<DocumentDeposeVue> recus = new ArrayList<>();
        private Accuse accuse = Accuse.accepte("CTRL-1");

        @Override
        public Accuse envoyer(DestinationMllp destination, DocumentDeposeVue document) {
            recus.add(document);
            return accuse;
        }
    }

    DepotsNotesGestionnairesTest() {
        types.designer(locataire);
        new VoisinsIntervention.Catalogues().designer(locataire);
        interventions.ajouter(intervention);
        patients.connaitre(intervention.identite().patient().valeur());
        annuaire.inscrire(locataire, PHARMACIENNE.sujet(), "Léa Roy");
    }

    private void choisir(StrategieDepotDossier choisie) {
        notes.enregistrer(locataire, new ParametresNotes(Optional.empty(), new ParametresNotes.Depot(choisie,
                choisie == StrategieDepotDossier.HL7_MDM ? Optional.of(MOTEUR) : Optional.empty())));
    }

    private NoteId signee() {
        VoisinsIntervention.Catalogues catalogues = new VoisinsIntervention.Catalogues();
        catalogues.designer(locataire);
        String modele = new CreerModeleNoteGestionnaire(new ModeleNoteValidator(types), notes, UUID::randomUUID, horloge).traiter(
                new CreerModeleNoteCommande(locataire, "REVISION", new CreerModeleNoteCommande.SaisieModele(Map.of("fr-CA", "Révision"),
                        "NOTE-ATB", "Le {{date}} : {{type}}.", true), PHARMACIENNE)).id().valeur().toString();
        NoteId note = new GenererNoteGestionnaire(new GenererNoteGestionnaire.Lectures(interventions.lecture(),
                new Habillage(catalogues, annuaire), notes), ecritures, UUID::randomUUID)
                .traiter(new GenererNoteCommande(locataire, intervention.id(), modele, "fr-CA", PHARMACIENNE)).id();
        signer(note);
        return note;
    }

    private void signer(NoteId note) {
        long version = notes.parId(locataire, note).orElseThrow().revision().version().numero();
        signature.traiter(new SignerNoteCommande(locataire, note, new SignerNoteCommande.Preuve("locale", "juste", Optional.empty()),
                new VersionAgregat(version), PHARMACIENNE));
    }

    private void modifierPuisSigner(NoteId note) {
        long version = notes.parId(locataire, note).orElseThrow().revision().version().numero();
        new ModifierNoteGestionnaire(ecritures).traiter(new ModifierNoteCommande(locataire, note, "Texte revu", new VersionAgregat(version),
                PHARMACIENNE));
        signer(note);
    }

    private List<DepotVue> depotsDe(NoteId note) {
        return new ListerDepotsGestionnaire(depots).parNote(locataire, note);
    }

    private DepotId premierDepot(NoteId note) {
        return new DepotId(depotsDe(note).getFirst().id());
    }

    @Test
    void doitNeRienDeposerSansStrategieDeDepot() {
        // Act
        NoteId note = signee();

        // Assert
        assertThat(depotsDe(note)).isEmpty();
    }

    @Test
    void doitCreerALaSignatureUnOriginalPuisUnRemplacementQuiCiteLaVersionDeposee() {
        // Arrange
        choisir(StrategieDepotDossier.HL7_MDM);
        NoteId note = signee();

        // Act
        modifierPuisSigner(note);

        // Assert
        assertThat(depotsDe(note)).extracting(DepotVue::version, DepotVue::remplacee, DepotVue::strategie)
                .containsExactly(tuple(1, Optional.empty(), "HL7_MDM"),
                        tuple(2, Optional.of(1), "HL7_MDM"));
        assertThat(depotsDe(note).getFirst().etat().cree()).isEqualTo(MAINTENANT);
    }

    @Test
    void doitConsignerPuisEnvoyerLaVersionSigneeEtDeposerALAccuse() {
        // Arrange
        choisir(StrategieDepotDossier.HL7_MDM);
        NoteId note = signee();

        // Act
        depot.traiter(new DeposerNotesCommande(locataire));

        // Assert
        assertThat(publications.evenements()).filteredOn(NoteDeposee.class::isInstance).singleElement()
                .isEqualTo(new NoteDeposee(locataire, DeposerNotesGestionnaire.DEPOSANT, note.valeur(),
                        intervention.identite().patient().valeur()));
        assertThat(envoi.recus).singleElement().satisfies(recu -> {
            assertThat(recu.versions()).isEqualTo(new DocumentDeposeVue.Versions(1, Optional.empty()));
            assertThat(recu.document().signature()).hasValueSatisfying(signee -> assertThat(signee.signataire()).isEqualTo("Léa Roy"));
            assertThat(recu.document().edition().langue()).isEqualTo("fr-CA");
            assertThat(recu.pdf()).startsWith('%', 'P');
            assertThat(recu.toString()).doesNotContain("Léa Roy");
        });
        assertThat(depotsDe(note).getFirst().etat()).satisfies(etat -> {
            assertThat(etat.statut()).isEqualTo("DEPOSE");
            assertThat(etat.traite()).contains(MAINTENANT);
        });
    }

    @Test
    void doitGarderEnAttenteUnDepotRefuseParLeMoteurAvecSonMotif() {
        // Arrange
        choisir(StrategieDepotDossier.HL7_MDM);
        NoteId note = signee();
        envoi.accuse = EnvoiDossierUsager.Accuse.refuse("accuse-AE");

        // Act
        depot.traiter(new DeposerNotesCommande(locataire));

        // Assert
        assertThat(depotsDe(note).getFirst().etat()).satisfies(etat -> {
            assertThat(etat.statut()).isEqualTo("EN_ATTENTE");
            assertThat(etat.tentatives()).isEqualTo(1);
            assertThat(etat.motif()).contains("accuse-AE");
        });
    }

    @Test
    void doitEchouerSansEnvoyerQuandLeTenantNAPlusDeDestination() {
        // Arrange
        choisir(StrategieDepotDossier.HL7_MDM);
        NoteId note = signee();
        choisir(StrategieDepotDossier.RECUPERATION);

        // Act
        depot.traiter(new DeposerNotesCommande(locataire));

        // Assert
        assertThat(envoi.recus).isEmpty();
        assertThat(depotsDe(note).getFirst().etat().motif()).contains(DeposerNotesGestionnaire.DESTINATION_ABSENTE);
        assertThat(depotsDe(note).getFirst().strategie()).isEqualTo("HL7_MDM");
    }

    @Test
    void doitRejouerUnDepotEnEchecApresCinqRefus() {
        // Arrange
        choisir(StrategieDepotDossier.HL7_MDM);
        NoteId note = signee();
        envoi.accuse = EnvoiDossierUsager.Accuse.refuse(EnvoiDossierUsager.CONNEXION_IMPOSSIBLE);
        IntStream.range(0, DepotNote.TENTATIVES_MAXIMALES).forEach(passage -> depot.traiter(new DeposerNotesCommande(locataire)));
        String statutAvant = depotsDe(note).getFirst().etat().statut();

        // Act
        new RejouerDepotGestionnaire(depots, unite).traiter(new OperationDepotCommande(locataire, premierDepot(note), SYSTEME));

        // Assert
        assertThat(statutAvant).isEqualTo("ECHEC");
        assertThat(depotsDe(note).getFirst().etat()).satisfies(etat -> {
            assertThat(etat.statut()).isEqualTo("EN_ATTENTE");
            assertThat(etat.tentatives()).isZero();
        });
    }

    @Test
    void doitRemettreLeDocumentARecupererApresAvoirConsigneAuNomDuCompteQuiRecupere() {
        // Arrange
        choisir(StrategieDepotDossier.RECUPERATION);
        NoteId note = signee();

        // Act
        byte[] pdf = recuperation.document(new OperationDepotCommande(locataire, premierDepot(note), SYSTEME));

        // Assert
        assertThat(pdf).startsWith('%', 'P');
        assertThat(publications.evenements()).filteredOn(NoteDeposee.class::isInstance).singleElement()
                .satisfies(evenement -> assertThat(((NoteDeposee) evenement).acteur()).isEqualTo(SYSTEME));
        assertThat(depotsDe(note).getFirst().etat().statut()).isEqualTo("EN_ATTENTE");
    }

    @Test
    void doitDeposerALAccuseDeRecuperation() {
        // Arrange
        choisir(StrategieDepotDossier.RECUPERATION);
        NoteId note = signee();

        // Act
        recuperation.accuser(new OperationDepotCommande(locataire, premierDepot(note), SYSTEME));

        // Assert
        assertThat(depotsDe(note).getFirst().etat().statut()).isEqualTo("DEPOSE");
    }

    @Test
    void doitRefuserUnSecondAccuseDeRecuperation() {
        // Arrange
        choisir(StrategieDepotDossier.RECUPERATION);
        NoteId note = signee();
        OperationDepotCommande accuse = new OperationDepotCommande(locataire, premierDepot(note), SYSTEME);
        recuperation.accuser(accuse);

        // Act & Assert
        assertThatThrownBy(() -> recuperation.accuser(accuse)).isInstanceOf(DepotNonRecuperable.class);
    }

    @Test
    void doitRefuserDeRemettreUnDepotHl7AuSystemeQuiRecupere() {
        // Arrange
        choisir(StrategieDepotDossier.HL7_MDM);
        NoteId note = signee();
        OperationDepotCommande commande = new OperationDepotCommande(locataire, premierDepot(note), SYSTEME);

        // Act & Assert
        assertThatThrownBy(() -> recuperation.document(commande)).isInstanceOf(DepotNonRecuperable.class);
    }

    @Test
    void doitListerLesDepotsFiltresDuTenant() {
        // Arrange
        choisir(StrategieDepotDossier.RECUPERATION);
        signee();

        // Act
        var page = new ListerDepotsGestionnaire(depots).traiter(new ListerDepotsRequete(locataire, new CriteresDepots(
                Optional.of(StatutDepotDossier.EN_ATTENTE), Optional.of(StrategieDepotDossier.RECUPERATION)), new Pagination(1, 20)));

        // Assert
        assertThat(page.total()).isEqualTo(1);
        assertThat(new ListerDepotsGestionnaire(depots).traiter(new ListerDepotsRequete(locataire, new CriteresDepots(
                Optional.of(StatutDepotDossier.DEPOSE), Optional.empty()), new Pagination(1, 20))).total()).isZero();
    }

    @Test
    void doitChoisirHl7AvecSaDestinationEnGardantLeNamImprime() {
        // Arrange
        UUID nam = UUID.randomUUID();
        notes.enregistrer(locataire, new ParametresNotes(Optional.of(nam)));

        // Act
        strategie.traiter(new DefinirDepotNotesCommande(locataire, "HL7_MDM", new DefinirDepotNotesCommande.Destination(
                Optional.of("moteur.cisss.qc.ca"), Optional.of(2575), true)));

        // Assert
        assertThat(new LireParametresNotesGestionnaire(notes, tenant -> Optional.empty(), tenant -> Optional.empty()).traiter(locataire)).satisfies(vue -> {
            assertThat(vue.typeAssuranceMaladie()).contains(nam);
            assertThat(vue.strategieDepot()).isEqualTo("HL7_MDM");
            assertThat(vue.destinationDepot()).contains(MOTEUR);
        });
    }

    @Test
    void doitIgnorerLaDestinationHorsHl7() {
        // Act
        strategie.traiter(new DefinirDepotNotesCommande(locataire, "RECUPERATION", new DefinirDepotNotesCommande.Destination(
                Optional.of("moteur"), Optional.of(2575), false)));

        // Assert
        assertThat(notes.lire(locataire).depot()).isEqualTo(new ParametresNotes.Depot(StrategieDepotDossier.RECUPERATION, Optional.empty()));
    }

    @Test
    void doitRefuserUneStrategieInconnueSurSonChamp() {
        // Arrange
        DefinirDepotNotesCommande inconnue = new DefinirDepotNotesCommande(locataire, "DSQ", DefinirDepotNotesCommande.Destination.AUCUNE);

        // Act & Assert
        assertThatThrownBy(() -> strategie.traiter(inconnue)).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().getFirst().code())
                .isEqualTo(DefinirDepotNotesGestionnaire.STRATEGIE_INCONNUE);
    }

    @Test
    void doitExigerLePortDuMoteurPourHl7() {
        // Arrange
        DefinirDepotNotesCommande sansPort = new DefinirDepotNotesCommande(locataire, "HL7_MDM", new DefinirDepotNotesCommande.Destination(
                Optional.of("moteur"), Optional.empty(), false));

        // Act & Assert
        assertThatThrownBy(() -> strategie.traiter(sansPort)).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().getFirst().code())
                .isEqualTo(ParametresNotes.Depot.DESTINATION_REQUISE);
    }

    @Test
    void doitExigerLHoteDuMoteurPourHl7() {
        // Arrange
        DefinirDepotNotesCommande sansHote = new DefinirDepotNotesCommande(locataire, "HL7_MDM", DefinirDepotNotesCommande.Destination.AUCUNE);

        // Act & Assert
        assertThatThrownBy(() -> strategie.traiter(sansHote)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitGarderLaStrategieDeDepotQuandLeNamImprimeChange() {
        // Arrange
        choisir(StrategieDepotDossier.RECUPERATION);

        // Act
        new DefinirParametresNotesGestionnaire(notes).traiter(new DefinirParametresNotesCommande(locataire,
                Optional.of(UUID.randomUUID().toString())));

        // Assert
        assertThat(notes.lire(locataire).depot().strategie()).isEqualTo(StrategieDepotDossier.RECUPERATION);
    }

    @Test
    void doitRefuserDAssemblerUneVersionQueLaNoteNAPas() {
        // Arrange
        var note = notes.parId(locataire, signee()).orElseThrow();

        // Act & Assert
        assertThatThrownBy(() -> assemblage.produire(locataire, note, 9, "fr-CA")).isInstanceOf(NoteIntrouvable.class);
    }
}
