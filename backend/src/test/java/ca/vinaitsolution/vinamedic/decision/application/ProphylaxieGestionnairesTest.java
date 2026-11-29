package ca.vinaitsolution.vinamedic.decision.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.commande.AnnulerChirurgieCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.SaisirChirurgieCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.AnnulerChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.SaisirChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireChirurgieRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerChirurgiesRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerTypesChirurgieRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerChirurgiesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerTypesChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.vue.ChirurgieVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.TypeChirurgieVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.evenement.ChirurgieEnregistree;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ChirurgieIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.ChirurgiesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.TypesChirurgieMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDecision;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.PatientsConnus;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.FIN;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.INCISION;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.SAISISSEUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * VM-11 CA-6, CA-7 : saisie d'un cas (usager du tenant, champs exigés nommés, publication dans l'unité de travail), annulation
 * motivée, liste nommée et libellée, lecture, types du tenant.
 */
class ProphylaxieGestionnairesTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID patient = UUID.randomUUID();
    private final ChirurgiesMemoire chirurgies = new ChirurgiesMemoire();
    private final VoisinsDecision voisins = new VoisinsDecision().nom(SAISISSEUR.sujet(), "Pharmacienne Essai");
    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final TypesChirurgieMemoire types = TypesChirurgieMemoire.de("ORTHO-PTH");
    private int transactions;
    private final UniteDeTravail unite = new UniteDeTravail() {
        @Override
        public <T> T executer(Supplier<T> traitement) {
            transactions++;
            return traitement.get();
        }
    };

    private SaisirChirurgieGestionnaire saisie() {
        return new SaisirChirurgieGestionnaire(chirurgies, new SaisirChirurgieGestionnaire.Lectures(
                new PatientsConnus(Set.of(patient.toString())), types),
                new SaisirChirurgieGestionnaire.Services(unite, voisins, UUID::randomUUID, horloge));
    }

    private ChirurgieId saisir() {
        return saisie().traiter(new SaisirChirurgieCommande(locataire, patient, "ORTHO-PTH", INCISION, FIN, SAISISSEUR));
    }

    private static List<String> champs(ValidationEchouee erreur) {
        return erreur.erreurs().stream().map(e -> e.champ() + "=" + e.code()).toList();
    }

    @Test
    void doitEnregistrerLeCasEtPublierSaSaisieDansLUniteDeTravail() {
        // Arrange
        SaisirChirurgieCommande commande = new SaisirChirurgieCommande(locataire, patient, "ORTHO-PTH", INCISION, FIN, SAISISSEUR);

        // Act
        ChirurgieId id = saisie().traiter(commande);

        // Assert
        assertThat(chirurgies.parId(locataire, id)).map(Chirurgie::acte).hasValueSatisfying(acte ->
                assertThat(acte.incisionLe()).isEqualTo(INCISION));
        assertThat(voisins.publies()).singleElement().isInstanceOfSatisfying(ChirurgieEnregistree.class, evenement -> {
            assertThat(evenement.raison()).isEqualTo(ChirurgieEnregistree.SAISIE);
            assertThat(evenement.patient()).isEqualTo(patient);
        });
        assertThat(transactions).isEqualTo(1);
    }

    @Test
    void doitNommerChaqueChampAbsent() {
        // Arrange
        SaisirChirurgieCommande commande = new SaisirChirurgieCommande(locataire, null, null, null, null, SAISISSEUR);

        // Act & Assert
        assertThatThrownBy(() -> saisie().traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(champs(erreur)).containsExactly("patientId=" + SaisirChirurgieGestionnaire.REQUIS,
                        "typeChirurgie=" + SaisirChirurgieGestionnaire.REQUIS, "incisionLe=" + SaisirChirurgieGestionnaire.REQUIS,
                        "finLe=" + SaisirChirurgieGestionnaire.REQUIS));
    }

    @Test
    void doitRapporterEnUneFoisLUsagerInconnuEtLesErreursDuCas() {
        // Arrange
        SaisirChirurgieCommande commande = new SaisirChirurgieCommande(locataire, UUID.randomUUID(), "APPENDICE", INCISION,
                INCISION.minusHours(1), SAISISSEUR);

        // Act & Assert
        assertThatThrownBy(() -> saisie().traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(champs(erreur)).containsExactly("patientId=" + SaisirChirurgieGestionnaire.PATIENT_INTROUVABLE,
                        "typeChirurgie=" + Chirurgie.TYPE_INVALIDE, "finLe=" + Chirurgie.FIN_INVALIDE));
    }

    @Test
    void doitNommerLaSeuleAbsenceDeLUsager() {
        // Arrange
        SaisirChirurgieCommande commande = new SaisirChirurgieCommande(locataire, null, "ORTHO-PTH", INCISION, FIN, SAISISSEUR);

        // Act & Assert
        assertThatThrownBy(() -> saisie().traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(champs(erreur)).containsExactly("patientId=" + SaisirChirurgieGestionnaire.REQUIS));
    }

    @Test
    void doitRefuserUnUsagerInconnuDuTenant() {
        // Arrange
        SaisirChirurgieCommande commande = new SaisirChirurgieCommande(locataire, UUID.randomUUID(), "ORTHO-PTH", INCISION, FIN,
                SAISISSEUR);

        // Act & Assert
        assertThatThrownBy(() -> saisie().traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(champs(erreur)).containsExactly("patientId=" + SaisirChirurgieGestionnaire.PATIENT_INTROUVABLE));
    }

    @Test
    void doitAnnulerLeCasEtPublierSonAnnulation() {
        // Arrange
        ChirurgieId id = saisir();
        AnnulerChirurgieGestionnaire annulation = new AnnulerChirurgieGestionnaire(chirurgies, unite, voisins, horloge);

        // Act
        VersionAgregat version = annulation.traiter(new AnnulerChirurgieCommande(locataire, id, "Mauvais usager",
                VersionAgregat.INITIALE, SAISISSEUR));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
        assertThat(chirurgies.parId(locataire, id).orElseThrow().annulation()).isPresent();
        assertThat(voisins.publies()).last().isInstanceOfSatisfying(ChirurgieEnregistree.class, evenement ->
                assertThat(evenement.raison()).isEqualTo(ChirurgieEnregistree.ANNULEE));
    }

    @Test
    void doitTenirPourIntrouvableLAnnulationDUnCasInconnu() {
        // Arrange
        AnnulerChirurgieGestionnaire annulation = new AnnulerChirurgieGestionnaire(chirurgies, unite, voisins, horloge);
        AnnulerChirurgieCommande commande = new AnnulerChirurgieCommande(locataire, new ChirurgieId(UUID.randomUUID()), "Erreur",
                VersionAgregat.INITIALE, SAISISSEUR);

        // Act & Assert
        assertThatThrownBy(() -> annulation.traiter(commande)).isInstanceOf(ChirurgieIntrouvable.class);
    }

    @Test
    void doitListerLesCasDeLUsagerNommesEtLibelles() {
        // Arrange
        saisir();
        ListerChirurgiesRequete requete = new ListerChirurgiesRequete(locataire, Optional.of(new PatientRef(patient)),
                Optional.empty(), Optional.empty(), new Pagination(1, 10));

        // Act
        Page<ChirurgieVue> page = new ListerChirurgiesGestionnaire(chirurgies, types, voisins).traiter(requete);

        // Assert
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.saisiePar()).contains("Pharmacienne Essai");
            assertThat(vue.typeLibelles()).isEqualTo(Map.of("fr-CA", "ORTHO-PTH"));
        });
    }

    @Test
    void doitRefuserUnePeriodeQuiFinitAvantDeCommencer() {
        // Arrange
        LocalDate jour = LocalDate.parse("2026-06-10");
        ListerChirurgiesRequete requete = new ListerChirurgiesRequete(locataire, Optional.empty(), Optional.of(jour),
                Optional.of(jour.minusDays(1)), new Pagination(1, 10));
        ListerChirurgiesGestionnaire liste = new ListerChirurgiesGestionnaire(chirurgies, types, voisins);

        // Act & Assert
        assertThatThrownBy(() -> liste.traiter(requete)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(champs(erreur)).containsExactly("au=" + ListerChirurgiesGestionnaire.PERIODE_INVALIDE));
    }

    @Test
    void doitAccepterUnePeriodeOuverteOuDUnSeulJour() {
        // Arrange
        LocalDate jour = INCISION.toLocalDate();
        saisir();
        ListerChirurgiesGestionnaire liste = new ListerChirurgiesGestionnaire(chirurgies, TypesChirurgieMemoire.de(), voisins);

        // Act
        Page<ChirurgieVue> page = liste.traiter(new ListerChirurgiesRequete(locataire, Optional.empty(), Optional.of(jour),
                Optional.of(jour), new Pagination(1, 10)));

        // Assert
        assertThat(page.total()).isEqualTo(1);
        assertThat(page.elements()).singleElement().satisfies(vue -> assertThat(vue.typeLibelles()).isEmpty());
        assertThat(liste.traiter(new ListerChirurgiesRequete(locataire, Optional.empty(), Optional.of(jour), Optional.empty(),
                new Pagination(1, 10))).total()).isEqualTo(1);
    }

    @Test
    void doitLireUnCasEtLesTypesDuTenant() {
        // Arrange
        ChirurgieId id = saisir();

        // Act
        Optional<ChirurgieVue> lue = new LireChirurgieGestionnaire(chirurgies, types, new VoisinsDecision())
                .traiter(new LireChirurgieRequete(locataire, id));

        // Assert
        assertThat(lue).hasValueSatisfying(vue -> assertThat(vue.saisiePar()).isEmpty());
        assertThat(new ListerTypesChirurgieGestionnaire(types).traiter(new ListerTypesChirurgieRequete(locataire)).stream()
                .map(TypeChirurgieVue::code).toList()).containsExactly("ORTHO-PTH");
    }
}
