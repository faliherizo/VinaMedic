package ca.vinaitsolution.vinamedic.consommation.domaine;

import java.util.Set;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Medecin;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Dose;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.VolumeDepasse;
import ca.vinaitsolution.vinamedic.consommation.domaine.service.CalculConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AxeRegroupement;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CleLigne;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DemandeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FiltresConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.MotifNonCalculable;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.ResultatConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.SourcesCalcul;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.A;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.C;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.H1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.H2;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.LIEU_A;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.LIEU_C;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.P1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.P5;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.S1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.S5;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.demande;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.dose;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.indicateurs;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.presence;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.sources;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Calcul de DDD, DOT et LOT pour 1 000 jours-présence (EF-08) ; jeu de référence de la fiche VM-07 §9 calculé à la main. */
class CalculConsommationTest {

    private static final FiltresConsommation AUCUN = FiltresConsommation.aucun();

    @Test
    void doitRendreLesIndicateursDesUnitesAuCentiemePres() {
        // Arrange
        DemandeConsommation demande = demande(AUCUN, AxeRegroupement.UNITE);

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande, sources());

        // Assert
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::indicateurs).containsExactly(
                indicateurs("3.69 6 6 410.05 666.67 666.67 7 0"), indicateurs("5.41 8 7 416.21 615.38 538.46 10 2"));
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::joursPresence).containsExactly(9L, 13L);
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::cle).containsExactly(
                new CleLigne(Optional.empty(), Optional.of(A), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()),
                new CleLigne(Optional.empty(), Optional.of(JeuReferenceDomaine.B), Optional.empty(), Optional.empty(),
                        Optional.empty(), Optional.empty()));
    }

    @Test
    void doitCompterUneFoisAuTotalLeJourVentileSurDeuxUnites() {
        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN, AxeRegroupement.UNITE), sources());

        // Assert
        assertThat(resultat.total()).isEqualTo(indicateurs("9.10 13 12 413.69 590.91 545.45 17 2"));
        assertThat(resultat.joursPresence()).isEqualTo(22);
    }

    @Test
    void doitRendreLesIndicateursParMoleculeDansLOrdreDesCodes() {
        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN, AxeRegroupement.MOLECULE), sources());

        // Assert
        assertThat(resultat.lignes()).extracting(ligne -> ligne.cle().molecule().orElseThrow())
                .containsExactly("AMOX", "CEFTRI", "FOSFO", "PIP-TAZO", "VANCO");
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::indicateurs).containsExactly(
                indicateurs("4.33 5 5 196.97 227.27 227.27 6 0"), indicateurs("2.00 2 2 90.91 90.91 90.91 2 0"),
                indicateurs("0.00 1 1 0.00 45.45 45.45 1 1"), indicateurs("1.14 3 3 51.95 136.36 136.36 5 1"),
                indicateurs("1.63 2 2 73.86 90.91 90.91 3 0"));
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::joursPresence).containsOnly(22L);
    }

    @Test
    void doitVentilerUneMoleculeParVoie() {
        // Arrange
        DemandeConsommation demande = demande(JeuReferenceDomaine.molecules("AMOX"), AxeRegroupement.MOLECULE,
                AxeRegroupement.VOIE);

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande, sources());

        // Assert
        assertThat(resultat.lignes()).extracting(ligne -> ligne.cle().voie().orElseThrow()).containsExactly("IV", "PO");
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::indicateurs).containsExactly(
                indicateurs("0.33 1 1 15.15 45.45 45.45 1 0"), indicateurs("4.00 4 4 181.82 181.82 181.82 5 0"));
    }

    @Test
    void doitAppliquerLaDddReviseeAPartirDeSaDateDEffetSeulement() {
        // Arrange
        DemandeConsommation demande = demande(JeuReferenceDomaine.voies("PO"));

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande, sources());

        // Assert
        assertThat(resultat.total()).isEqualTo(indicateurs("4.00 4 4 181.82 181.82 181.82 5 0"));
    }

    @Test
    void doitSurestimerLaConsommationSansLaRevisionDeLaDdd() {
        // Arrange
        SourcesCalcul sansRevision = JeuReferenceDomaine.sources(JeuReferenceDomaine.moleculesSansRevision());

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(JeuReferenceDomaine.voies("PO")), sansRevision);

        // Assert
        assertThat(resultat.total()).isEqualTo(indicateurs("5.00 4 4 227.27 181.82 181.82 5 0"));
    }

    @Test
    void doitRestreindreLaPopulationParPrefixeAtc() {
        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(JeuReferenceDomaine.classes("J01D")), sources());

        // Assert
        assertThat(resultat.total()).isEqualTo(indicateurs("2.00 2 2 90.91 90.91 90.91 2 0"));
        assertThat(resultat.nonCalculables()).containsExactly(new ResultatConsommation.NonCalculable(
                MotifNonCalculable.SEJOUR_INCONNU, 1, new TreeSet<>(List.of("CEFTRI"))));
        assertThat(resultat.lignes()).isEmpty();
    }

    @Test
    void doitRestreindreLaPopulationALUniteFiltreeEtSignalerAPartLesDosesHorsSejour() {
        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(JeuReferenceDomaine.unites(A)), sources());

        // Assert
        assertThat(resultat.total()).isEqualTo(indicateurs("3.69 6 6 410.05 666.67 666.67 7 0"));
        assertThat(resultat.joursPresence()).isEqualTo(9);
        assertThat(resultat.nonCalculables()).containsExactly(new ResultatConsommation.NonCalculable(
                MotifNonCalculable.HORS_SEJOUR_NON_ATTRIBUABLE, 1, new TreeSet<>(List.of("CEFTRI"))));
    }

    @Test
    void doitSignalerChaqueMotifNonCalculableAvecSesMolecules() {
        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN), sources());

        // Assert
        assertThat(resultat.nonCalculables()).containsExactly(
                new ResultatConsommation.NonCalculable(MotifNonCalculable.DDD_ABSENTE, 1, new TreeSet<>(List.of("FOSFO"))),
                new ResultatConsommation.NonCalculable(MotifNonCalculable.UNITE_NON_CONVERTIBLE, 1,
                        new TreeSet<>(List.of("PIP-TAZO"))),
                new ResultatConsommation.NonCalculable(MotifNonCalculable.SEJOUR_INCONNU, 1, new TreeSet<>(List.of("CEFTRI"))));
    }

    @Test
    void doitRegrouperLesAdministrationsDUnMemeMotif() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(List.of(dose(P5, "2026-07-03T08:00", "CEFTRI 1 G IV"),
                dose(P5, "2026-07-04T08:00", "AMOX 1 G PO"), dose(P5, "2026-07-05T08:00", "CEFTRI 1 G IV")),
                JeuReferenceDomaine.molecules(), TableConversions.vide(), List.of());

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN), sources);

        // Assert
        assertThat(resultat.nonCalculables()).containsExactly(new ResultatConsommation.NonCalculable(
                MotifNonCalculable.SEJOUR_INCONNU, 3, new TreeSet<>(List.of("AMOX", "CEFTRI"))));
        assertThat(resultat.total()).isEqualTo(indicateurs("0.00 0 0 - - - 0 0"));
    }

    @Test
    void doitNeRendreAucuneLigneSansAxe() {
        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN), sources());

        // Assert
        assertThat(resultat.lignes()).isEmpty();
    }

    @Test
    void doitRendreChaqueUniteDeLaPopulationMemeSansConsommation() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(List.of(dose(P1, "2026-07-02T08:00", "CEFTRI 2 G IV")),
                JeuReferenceDomaine.molecules(), TableConversions.vide(), List.of(
                presence(S1, P1, LIEU_A, "2026-07-01T08:00/2026-07-04T08:00"),
                presence(S5, P5, LIEU_C, "2026-07-08T08:00/")));

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN, AxeRegroupement.UNITE), sources);

        // Assert
        assertThat(resultat.lignes()).extracting(ligne -> ligne.cle().unite().orElseThrow()).containsExactly(A, C);
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::indicateurs).containsExactly(
                indicateurs("1.00 1 1 333.33 333.33 333.33 1 0"), indicateurs("0.00 0 0 0.00 0.00 0.00 0 0"));
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::joursPresence).containsExactly(3L, 3L);
    }

    @Test
    void doitTotaliserLesUnitesDUneInstallation() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(JeuReferenceDomaine.doses(), JeuReferenceDomaine.molecules(),
                JeuReferenceDomaine.CONVERSIONS, List.of(JeuReferenceDomaine.presences().get(0),
                JeuReferenceDomaine.presences().get(1), JeuReferenceDomaine.presences().get(2),
                JeuReferenceDomaine.presences().get(3), presence(S5, P5, LIEU_C, "2026-07-08T08:00/")));

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN, AxeRegroupement.INSTALLATION), sources);

        // Assert
        assertThat(resultat.lignes()).extracting(ligne -> ligne.cle().installation().orElseThrow()).containsExactly(H1, H2);
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::joursPresence).containsExactly(22L, 3L);
        assertThat(resultat.lignes().getFirst().indicateurs()).isEqualTo(indicateurs("9.10 13 12 413.69 590.91 545.45 17 2"));
    }

    @Test
    void doitNeRendreQueLesLignesConsommeesPourUnAxeQuiNEstPasUnLieu() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(List.of(dose(P1, "2026-07-02T08:00", "CEFTRI 2 G IV")),
                JeuReferenceDomaine.molecules(), TableConversions.vide(), List.of(
                presence(S1, P1, LIEU_A, "2026-07-01T08:00/"), presence(S5, P5, LIEU_C, "2026-07-08T08:00/")));

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN, AxeRegroupement.UNITE,
                AxeRegroupement.MOLECULE), sources);

        // Assert
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::cle).containsExactly(new CleLigne(Optional.empty(),
                Optional.of(A), Optional.of("CEFTRI"), Optional.empty(), Optional.empty(), Optional.empty()));
        assertThat(resultat.lignes()).extracting(ResultatConsommation.Ligne::joursPresence).containsExactly(10L);
    }

    @Test
    void doitExclureLesDosesDesLieuxHorsDesFiltres() {
        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(JeuReferenceDomaine.installations(H2)), sources());

        // Assert
        assertThat(resultat.total()).isEqualTo(indicateurs("0.00 0 0 - - - 0 0"));
        assertThat(resultat.joursPresence()).isZero();
        assertThat(resultat.nonCalculables()).containsExactly(new ResultatConsommation.NonCalculable(
                MotifNonCalculable.HORS_SEJOUR_NON_ATTRIBUABLE, 1, new TreeSet<>(List.of("CEFTRI"))));
    }

    @Test
    void doitTaireLesIndicateursPour1000SansJourPresence() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(List.of(dose(P1, "2026-07-04T09:00", "VANCO 1000 MG IV")),
                JeuReferenceDomaine.molecules(), JeuReferenceDomaine.CONVERSIONS,
                List.of(presence(S1, P1, LIEU_A, "2026-07-04T08:00/2026-07-04T20:00")));

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN), sources);

        // Assert
        assertThat(resultat.total()).isEqualTo(indicateurs("0.50 1 1 - - - 1 0"));
        assertThat(resultat.joursPresence()).isZero();
    }

    @Test
    void doitCompterUneMoleculeHorsReferentielCommeSansDdd() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(List.of(dose(P1, "2026-07-02T08:00", "INCONNU 1 G IV")), Map.of(),
                TableConversions.vide(), List.of(presence(S1, P1, LIEU_A, "2026-07-01T00:00/")));

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN), sources);

        // Assert
        assertThat(resultat.total()).isEqualTo(indicateurs("0.00 1 1 0.00 100.00 100.00 1 1"));
        assertThat(resultat.nonCalculables()).containsExactly(new ResultatConsommation.NonCalculable(
                MotifNonCalculable.DDD_ABSENTE, 1, new TreeSet<>(List.of("INCONNU"))));
    }

    @Test
    void doitExclureUneMoleculeHorsReferentielDUnFiltreDeClasse() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(List.of(dose(P1, "2026-07-02T08:00", "INCONNU 1 G IV")), Map.of(),
                TableConversions.vide(), List.of(presence(S1, P1, LIEU_A, "2026-07-01T00:00/")));

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(JeuReferenceDomaine.classes("J")), sources);

        // Assert
        assertThat(resultat.total().administrations()).isZero();
        assertThat(resultat.nonCalculables()).isEmpty();
    }

    @Test
    void doitRendreDixMilleLignes() {
        // Arrange
        SourcesCalcul sources = JeuReferenceDomaine.volumineux(CalculConsommation.LIGNES_MAXIMUM);

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN, AxeRegroupement.MOLECULE), sources);

        // Assert
        assertThat(resultat.lignes()).hasSize(10_000);
    }

    @Test
    void doitRefuserPlusDeDixMilleLignes() {
        // Arrange
        SourcesCalcul sources = JeuReferenceDomaine.volumineux(CalculConsommation.LIGNES_MAXIMUM + 1);

        // Act & Assert
        assertThatExceptionOfType(VolumeDepasse.class).isThrownBy(() -> CalculConsommation.calculer(
                demande(AUCUN, AxeRegroupement.MOLECULE), sources)).extracting(VolumeDepasse::code)
                .isEqualTo("consommation.volume.depasse");
    }

    @Test
    void doitIgnorerLesDosesHorsPeriode() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(List.of(dose(P1, "2026-06-30T23:59", "CEFTRI 2 G IV"),
                dose(P1, "2026-07-11T00:00", "CEFTRI 2 G IV")), JeuReferenceDomaine.molecules(), TableConversions.vide(),
                List.of(presence(S1, P1, LIEU_A, "2026-06-01T00:00/")));

        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN), sources);

        // Assert
        assertThat(resultat.total()).isEqualTo(indicateurs("0.00 0 0 0.00 0.00 0.00 0 0"));
        assertThat(resultat.joursPresence()).isEqualTo(10);
    }

    /** Jeu de référence dont les doses de P1 sont prescrites par la Dre Tremblay, celles de P2 par le Dr Gagnon (VM-18). */
    private static SourcesCalcul sourcesAvecMedecins() {
        SourcesCalcul reference = sources();
        List<Dose> doses = reference.doses().stream().map(dose -> new Dose(dose.patient(), dose.sejour(), dose.produit(), dose.instant(),
                dose.patient().equals(JeuReferenceDomaine.P1) ? Optional.of(new Medecin("1234567", Optional.of("Tremblay, Anne")))
                        : dose.patient().equals(JeuReferenceDomaine.P2) ? Optional.of(new Medecin("7654321", Optional.empty()))
                        : Optional.<Medecin>empty())).toList();
        return new SourcesCalcul(doses, reference.molecules(), reference.conversions(), reference.presences());
    }

    @Test
    void doitVentilerParMedecinPrescripteurSansRienPerdreDuTotal() {
        // Act
        ResultatConsommation resultat = CalculConsommation.calculer(demande(AUCUN, AxeRegroupement.MEDECIN), sourcesAvecMedecins());

        // Assert
        assertThat(resultat.lignes()).extracting(ligne -> ligne.cle().medecin().map(Medecin::identifiant).orElse("aucun"))
                .containsExactly("aucun", "1234567", "7654321");
        assertThat(resultat.lignes().stream().mapToLong(ligne -> ligne.indicateurs().administrations()).sum())
                .isEqualTo(resultat.total().administrations());
    }

    @Test
    void doitRestreindreLaPopulationAuMedecinFiltre() {
        // Arrange
        ResultatConsommation ventile = CalculConsommation.calculer(demande(AUCUN, AxeRegroupement.MEDECIN), sourcesAvecMedecins());
        FiltresConsommation tremblay = new FiltresConsommation(Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of("1234567"));

        // Act
        ResultatConsommation filtre = CalculConsommation.calculer(demande(tremblay), sourcesAvecMedecins());

        // Assert
        assertThat(filtre.total().administrations()).isPositive().isEqualTo(ventile.lignes().stream()
                .filter(ligne -> ligne.cle().medecin().filter(medecin -> medecin.identifiant().equals("1234567")).isPresent())
                .findFirst().orElseThrow().indicateurs().administrations());
    }
}
