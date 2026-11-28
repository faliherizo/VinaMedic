package ca.vinaitsolution.vinamedic.microbiologie.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.CalculerAntibiogrammeCumuleRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.CalculerAntibiogrammeCumuleGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LibellesAntibiogrammeGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue.AntimicrobienCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue.OrganismeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.PerimetreCumulTropLarge;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CaseCumulee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CompteInterpretations;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PourcentageSensible;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.SeuilIsolats;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeCumuleMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammesMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.ParametresCumulMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.VoisinsMicrobiologie;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.ECOLI;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.SAUR;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.SEJOUR_P1;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.URINE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Antibiogramme cumulé calculé (VM-14, CA du § 6) : seuil du tenant, filtres de colonnes, unités, libellés. */
class CalculerAntibiogrammeCumuleTest {

    private static final LocalDate DU = LocalDate.parse("2026-01-01");
    private static final LocalDate AU = LocalDate.parse("2026-06-30");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final AntibiogrammesMemoire stockage = new AntibiogrammesMemoire();
    private final ParametresCumulMemoire parametres = new ParametresCumulMemoire();
    private final VoisinsMicrobiologie voisins = new VoisinsMicrobiologie(locataire);
    private final List<PresenceUniteVue> presences = new ArrayList<>();
    private final List<Set<String>> unitesDemandees = new ArrayList<>();
    private final PresencesUnites parcours = (tenant, perimetre, periode, limite) -> {
        unitesDemandees.add(perimetre.unites().orElseThrow());
        return new LotPresencesVue(presences.stream().limit(limite).toList(), presences.size() > limite);
    };
    private final CalculerAntibiogrammeCumuleGestionnaire calcul = new CalculerAntibiogrammeCumuleGestionnaire(parametres, parcours,
            new AntibiogrammeCumuleMemoire(stockage), new LibellesAntibiogrammeGestionnaire(voisins, voisins, voisins));

    @BeforeEach
    void enregistrerLeJeuDeReference() {
        JeuCumulReference.enregistrer(locataire, new LocataireId(UUID.randomUUID()), stockage::ajouter, stockage::ajouterVersion);
        voisins.valeurFixe(voisins.catalogueOrganismes(), ECOLI, "ECOLI", true);
        voisins.antimicrobien("CEFTRI", "CRO", "J01DD04");
        voisins.antimicrobien("MERO", "MEM", "J01DH02");
        voisins.antimicrobien("VANCO", "VAN", "J01XA01");
    }

    private void definirSeuil(int seuil, Set<UUID> depistage) {
        ParametresCumul courants = parametres.charger(locataire);
        VersionAgregat lue = courants.revision().version();
        courants.redefinir(new ParametresCumul.Definition(new SeuilIsolats(seuil), depistage), new Modification(lue,
                new Acteur("alice"), Instant.parse("2026-11-20T15:00:00Z")));
        parametres.enregistrer(courants, lue);
    }

    private static CriteresCumul filtres(List<UUID> unites, List<String> antimicrobiens, List<String> classes) {
        return new CriteresCumul(Optional.of(DU), Optional.of(AU), List.of(), unites, List.of(), List.of(), antimicrobiens, classes);
    }

    private AntibiogrammeCumuleVue calculer(CriteresCumul filtres) {
        return calcul.traiter(new CalculerAntibiogrammeCumuleRequete(locataire, filtres));
    }

    @Test
    void doitCalculerLeJeuDeReferenceAuSeuilDuTenant() {
        // Arrange
        definirSeuil(3, Set.of());

        // Act
        AntibiogrammeCumuleVue vue = calculer(filtres(List.of(), List.of(), List.of()));

        // Assert
        assertThat(vue.seuilMinimal()).isEqualTo(3);
        assertThat(vue.versionParametres()).isEqualTo(1);
        assertThat(vue.premiersIsolats()).isEqualTo(6);
        assertThat(vue.organismes()).extracting(OrganismeCumule::id, OrganismeCumule::code, OrganismeCumule::isolats)
                .containsExactly(tuple(ECOLI, Optional.of("ECOLI"), 5),
                        tuple(SAUR, Optional.empty(), 1));
        assertThat(vue.antimicrobiens()).extracting(AntimicrobienCumule::code, AntimicrobienCumule::classeAtc)
                .containsExactly(tuple("CEFTRI", Optional.of("J01DD")),
                        tuple("MERO", Optional.of("J01DH")),
                        tuple("VANCO", Optional.of("J01XA")));
        assertThat(vue.cases()).containsExactlyInAnyOrder(
                new CaseCumulee(ECOLI, new CodeAntimicrobien("CEFTRI"), new CompteInterpretations(3, 1, 1),
                        Optional.of(new PourcentageSensible(new BigDecimal("60.00"))), false),
                new CaseCumulee(ECOLI, new CodeAntimicrobien("MERO"), new CompteInterpretations(3, 0, 0),
                        Optional.of(new PourcentageSensible(new BigDecimal("100.00"))), false),
                new CaseCumulee(SAUR, new CodeAntimicrobien("VANCO"), new CompteInterpretations(1, 0, 0), Optional.empty(), true));
    }

    @Test
    void doitMasquerToutesLesCasesAuSeuilDeLaNormeTantQueRienNEstParametre() {
        // Act
        AntibiogrammeCumuleVue vue = calculer(filtres(List.of(), List.of(), List.of()));

        // Assert
        assertThat(vue.seuilMinimal()).isEqualTo(30);
        assertThat(vue.versionParametres()).isZero();
        assertThat(vue.cases()).hasSize(3).allSatisfy(cellule -> assertThat(cellule.estSousSeuil()).isTrue());
    }

    @Test
    void doitExclureLesSpecimensDeDepistageDuTenant() {
        // Arrange
        definirSeuil(1, Set.of(URINE));

        // Act
        AntibiogrammeCumuleVue vue = calculer(filtres(List.of(), List.of(), List.of()));

        // Assert
        assertThat(vue.organismes()).extracting(OrganismeCumule::isolats).containsExactly(1, 1);
        assertThat(vue.premiersIsolats()).isEqualTo(2);
    }

    @ParameterizedTest(name = "antimicrobien={0} classe={1} → {2}")
    @CsvSource(delimiter = '|', value = {"MERO||MERO", "|J01DH|MERO", "|J01D|CEFTRI MERO", "CEFTRI VANCO|J01D|CEFTRI",
            "|J01X J01DD|CEFTRI VANCO"})
    void doitFiltrerLesColonnesApresLePremierIsolat(String antimicrobiens, String classes, String attendues) {
        // Arrange
        CriteresCumul demande = filtres(List.of(), liste(antimicrobiens), liste(classes));

        // Act
        AntibiogrammeCumuleVue vue = calculer(demande);

        // Assert
        assertThat(vue.antimicrobiens()).extracting(AntimicrobienCumule::code).containsExactlyElementsOf(liste(attendues));
        assertThat(vue.premiersIsolats()).isEqualTo(6);
    }

    @Test
    void doitEcarterDUnFiltreDeClasseUneMoleculeAbsenteDuReferentiel() {
        // Arrange
        VoisinsMicrobiologie sansReferentiel = new VoisinsMicrobiologie(locataire);
        CalculerAntibiogrammeCumuleGestionnaire sansLibelles = new CalculerAntibiogrammeCumuleGestionnaire(parametres, parcours,
                new AntibiogrammeCumuleMemoire(stockage), new LibellesAntibiogrammeGestionnaire(sansReferentiel, sansReferentiel,
                sansReferentiel));

        // Act
        AntibiogrammeCumuleVue vue = sansLibelles.traiter(new CalculerAntibiogrammeCumuleRequete(locataire,
                filtres(List.of(), List.of(), List.of("J01"))));

        // Assert
        assertThat(vue.antimicrobiens()).isEmpty();
        assertThat(vue.cases()).isEmpty();
        assertThat(vue.organismes()).extracting(OrganismeCumule::libelles).containsOnly(Map.of());
    }

    @Test
    void doitRendreSansLibelleUneMoleculeAbsenteDuReferentiel() {
        // Arrange
        VoisinsMicrobiologie sansReferentiel = new VoisinsMicrobiologie(locataire);
        CalculerAntibiogrammeCumuleGestionnaire sansLibelles = new CalculerAntibiogrammeCumuleGestionnaire(parametres, parcours,
                new AntibiogrammeCumuleMemoire(stockage), new LibellesAntibiogrammeGestionnaire(sansReferentiel, sansReferentiel,
                sansReferentiel));

        // Act
        AntibiogrammeCumuleVue vue = sansLibelles.traiter(new CalculerAntibiogrammeCumuleRequete(locataire,
                filtres(List.of(), List.of(), List.of())));

        // Assert
        assertThat(vue.antimicrobiens()).extracting(AntimicrobienCumule::code, AntimicrobienCumule::abreviation)
                .containsExactly(tuple("CEFTRI", Optional.empty()),
                        tuple("MERO", Optional.empty()),
                        tuple("VANCO", Optional.empty()));
    }

    @Test
    void doitAttribuerLesIsolatsAuxUnitesSelonLesPresencesDuParcours() {
        // Arrange
        UUID unite = UUID.randomUUID();
        presences.add(new PresenceUniteVue(SEJOUR_P1, UUID.randomUUID(), UUID.randomUUID(), unite, LocalDateTime.parse("2026-01-01T00:00"),
                LocalDateTime.parse("2026-02-01T00:00")));

        // Act
        AntibiogrammeCumuleVue vue = calculer(filtres(List.of(unite), List.of(), List.of()));

        // Assert
        assertThat(unitesDemandees).containsExactly(Set.of(unite.toString()));
        assertThat(vue.premiersIsolats()).isEqualTo(1);
        assertThat(vue.organismes()).extracting(OrganismeCumule::id).containsExactly(ECOLI);
    }

    @Test
    void doitRefuserUnPerimetreDUnitesTropLarge() {
        // Arrange
        presences.addAll(Collections.nCopies(CalculerAntibiogrammeCumuleGestionnaire.PRESENCES_MAXIMUM + 1,
                new PresenceUniteVue(SEJOUR_P1, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), LocalDateTime.parse("2026-01-01T00:00"),
                        LocalDateTime.parse("2026-02-01T00:00"))));
        CriteresCumul demande = filtres(List.of(UUID.randomUUID()), List.of(), List.of());

        // Act & Assert
        assertThatExceptionOfType(PerimetreCumulTropLarge.class).isThrownBy(() -> calculer(demande));
    }

    @Test
    void doitNeRienRendreAUnTenantSansIsolat() {
        // Act
        AntibiogrammeCumuleVue vue = calcul.traiter(new CalculerAntibiogrammeCumuleRequete(new LocataireId(UUID.randomUUID()),
                filtres(List.of(), List.of(), List.of())));

        // Assert
        assertThat(vue.organismes()).isEmpty();
        assertThat(vue.cases()).isEmpty();
        assertThat(vue.premiersIsolats()).isZero();
    }

    @Test
    void doitRefuserDesFiltresInvalidesAvantTouteLecture() {
        // Arrange
        CriteresCumul sansPeriode = new CriteresCumul(Optional.empty(), Optional.of(AU), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calculer(sansPeriode))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("du", "commun.validation.requis")));
    }

    private static List<String> liste(String valeurs) {
        return valeurs == null ? List.of() : Arrays.asList(valeurs.split(" "));
    }
}
