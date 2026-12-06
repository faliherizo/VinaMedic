package ca.vinaitsolution.vinamedic.consommation.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPopulationVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.LotAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PrescripteurVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des quatre ports lus par la consommation (VM-07, CA-8) — administrations en vigueur et référentiel des DDD
 * (pharmacie), présences par unité (parcours, port partagé avec VM-14), structure (organisation, VM-14) —, exécuté contre les adaptateurs SQL sur PostgreSQL
 * réel et contre {@link SourcesConsommationMemoire} (LSP). Les crochets d'arrangement décrivent les faits sources (administration
 * reçue, annulée, remplacée ; séjour et ses mouvements ; antimicrobien et ses DDD ; installation et ses unités).
 */
public interface PortsPubliesVm07Contrat {

    LocalDate DU = LocalDate.of(2026, 7, 1);
    LocalDate AU = LocalDate.of(2026, 7, 3);
    PeriodeAdministrationsVue PERIODE = new PeriodeAdministrationsVue(DU, AU);
    int LIMITE = 100;

    AdministrationsAntimicrobiens administrations();

    CatalogueDdd catalogue();

    PresencesUnites presences();

    RepertoireInstallations structure();

    /** Tenant propre à l'essai. */
    LocataireId tenant();

    /** Une administration reçue (ajout) dans le tenant ; rend son identifiant. */
    UUID administrer(LocataireId locataire, Administration administration);

    /** L'administration est annulée par la source (RXA-21 D) : une ligne d'annulation la clôt. */
    void annuler(LocataireId locataire, UUID administration);

    /** L'administration est remplacée (RXA-21 U) par la même, de cette quantité ; rend l'identifiant de la remplaçante. */
    UUID remplacer(LocataireId locataire, UUID administration, BigDecimal quantite);

    void antimicrobien(LocataireId locataire, Antimicrobien antimicrobien);

    void sejour(LocataireId locataire, Sejour sejour);

    void installation(LocataireId locataire, Installation installation);

    /** Installation et ses unités, telles que l'organisation les enregistre. */
    record Installation(UUID id, String code, String nom, List<UniteVue> unites) {
    }

    /** Administration reçue : usager, séjour transmis, produit, instant (le jour en découle), médecin prescripteur (ORC-12). */
    record Administration(UUID patient, Optional<UUID> sejour, String code, BigDecimal quantite, String unite, String voie,
                          LocalDateTime instant, Optional<PrescripteurVue> prescripteur) {

        public AdministrationPopulationVue vue() {
            return new AdministrationPopulationVue(patient, sejour, code, quantite, unite, voie, instant, instant.toLocalDate(),
                    prescripteur);
        }

        public Administration de(BigDecimal autreQuantite) {
            return new Administration(patient, sejour, code, autreQuantite, unite, voie, instant, prescripteur);
        }

        public Administration prescritePar(PrescripteurVue medecin) {
            return new Administration(patient, sejour, code, quantite, unite, voie, instant, Optional.of(medecin));
        }
    }

    /** Antimicrobien du référentiel et ses DDD datées ; la classe ATC est le niveau 4 du code. */
    record Antimicrobien(String code, String abreviation, String libelle, String codeAtc, List<DddVue> ddd) {
    }

    /** Séjour : usager, installation, mouvements dans l'ordre de leur rang. */
    record Sejour(UUID id, UUID patient, UUID installation, List<Mouvement> mouvements) {
    }

    /** Mouvement ADT : unité, début, nature (ADMISSION, TRANSFERT, SORTIE), annulé ou non. */
    record Mouvement(UUID unite, LocalDateTime debut, String nature, boolean annule) {
    }

    private static Administration dose(UUID patient, String code, LocalDateTime instant) {
        return new Administration(patient, Optional.empty(), code, new BigDecimal("4"), "G", "IV", instant, Optional.empty());
    }

    /** Période de présence couvrant ces jours, inclus. */
    private static PresencesUnites.Periode jours(LocalDate du, LocalDate au) {
        return new PresencesUnites.Periode(du.atStartOfDay(), au.plusDays(1).atStartOfDay());
    }

    private static LocalDateTime le(int jour, int heure) {
        return LocalDateTime.of(2026, 7, jour, heure, 0);
    }

    @Test
    default void doitRendreLesAdministrationsDeLaPeriodeJoursInclusDansLOrdreChronologique() {
        // Arrange
        UUID patient = UUID.randomUUID();
        UUID sejour = UUID.randomUUID();
        Administration premiere = new Administration(patient, Optional.of(sejour), "PIP-TAZO", new BigDecimal("4.5"), "G", "IV",
                le(1, 0), Optional.empty());
        Administration derniere = dose(patient, "VANCO", LocalDateTime.of(2026, 7, 3, 23, 59));
        administrer(tenant(), derniere);
        administrer(tenant(), dose(patient, "VANCO", LocalDateTime.of(2026, 6, 30, 23, 59)));
        administrer(tenant(), premiere);
        administrer(tenant(), dose(patient, "VANCO", le(4, 0)));

        // Act
        LotAdministrationsVue lot = administrations().enVigueur(tenant(), PERIODE, Set.of(), LIMITE);

        // Assert
        assertThat(lot.depasse()).isFalse();
        assertThat(lot.elements()).usingRecursiveFieldByFieldElementComparator(Comparaisons.DECIMAUX)
                .containsExactly(premiere.vue(), derniere.vue());
    }

    @Test
    default void doitRendreLeMedecinPrescripteurDeChaqueAdministration() {
        // Arrange
        UUID patient = UUID.randomUUID();
        Administration nommee = dose(patient, "VANCO", le(1, 8))
                .prescritePar(new PrescripteurVue("1234567", Optional.of("Tremblay, Anne")));
        Administration sansNom = dose(patient, "VANCO", le(1, 9)).prescritePar(new PrescripteurVue("7654321", Optional.empty()));
        Administration sansPrescripteur = dose(patient, "VANCO", le(1, 10));
        administrer(tenant(), nommee);
        administrer(tenant(), sansNom);
        administrer(tenant(), sansPrescripteur);

        // Act
        LotAdministrationsVue lot = administrations().enVigueur(tenant(), PERIODE, Set.of(), LIMITE);

        // Assert
        assertThat(lot.elements()).usingRecursiveFieldByFieldElementComparator(Comparaisons.DECIMAUX)
                .containsExactly(nommee.vue(), sansNom.vue(), sansPrescripteur.vue());
    }

    @Test
    default void doitExclureLAnnuleeEtLaRemplaceeEtRendreLaRemplacante() {
        // Arrange
        UUID patient = UUID.randomUUID();
        Administration annulee = dose(patient, "VANCO", le(1, 8));
        Administration remplacee = dose(patient, "VANCO", le(2, 8));
        annuler(tenant(), administrer(tenant(), annulee));
        remplacer(tenant(), administrer(tenant(), remplacee), new BigDecimal("1250"));

        // Act
        LotAdministrationsVue lot = administrations().enVigueur(tenant(), PERIODE, Set.of(), LIMITE);

        // Assert
        assertThat(lot.elements()).usingRecursiveFieldByFieldElementComparator(Comparaisons.DECIMAUX)
                .containsExactly(remplacee.de(new BigDecimal("1250")).vue());
    }

    @Test
    default void doitRestreindreLaPopulationAuxCodesDemandes() {
        // Arrange
        UUID patient = UUID.randomUUID();
        Administration vanco = dose(patient, "VANCO", le(1, 8));
        administrer(tenant(), vanco);
        administrer(tenant(), dose(patient, "PIP-TAZO", le(1, 9)));
        administrer(tenant(), dose(patient, "CEFTRI", le(1, 10)));

        // Act
        LotAdministrationsVue lot = administrations().enVigueur(tenant(), PERIODE, Set.of("VANCO", "AMOX"), LIMITE);

        // Assert
        assertThat(lot.elements()).usingRecursiveFieldByFieldElementComparator(Comparaisons.DECIMAUX)
                .containsExactly(vanco.vue());
    }

    @Test
    default void doitTenirDesCodesMalFormesPourAucun() {
        // Arrange
        administrer(tenant(), dose(UUID.randomUUID(), "VANCO", le(1, 8)));

        // Act
        LotAdministrationsVue lot = administrations().enVigueur(tenant(), PERIODE, Set.of("vanco ?"), LIMITE);

        // Assert
        assertThat(lot.elements()).isEmpty();
        assertThat(lot.depasse()).isFalse();
    }

    @Test
    default void doitSignalerQueLaLimiteDesAdministrationsEstDepassee() {
        // Arrange
        UUID patient = UUID.randomUUID();
        Administration premiere = dose(patient, "VANCO", le(1, 8));
        Administration deuxieme = dose(patient, "VANCO", le(1, 9));
        administrer(tenant(), premiere);
        administrer(tenant(), deuxieme);
        administrer(tenant(), dose(patient, "VANCO", le(1, 10)));

        // Act
        LotAdministrationsVue lot = administrations().enVigueur(tenant(), PERIODE, Set.of(), 2);

        // Assert
        assertThat(lot.depasse()).isTrue();
        assertThat(lot.elements()).usingRecursiveFieldByFieldElementComparator(Comparaisons.DECIMAUX)
                .containsExactly(premiere.vue(), deuxieme.vue());
    }

    @Test
    default void doitRendreLesAdministrationsDeLUsagerSeulement() {
        // Arrange
        UUID patient = UUID.randomUUID();
        Administration siennes = dose(patient, "VANCO", le(2, 8));
        administrer(tenant(), siennes);
        administrer(tenant(), dose(UUID.randomUUID(), "VANCO", le(2, 9)));
        administrer(tenant(), dose(patient, "VANCO", le(5, 9)));

        // Act
        LotAdministrationsVue lot = administrations().duPatient(tenant(), patient.toString(), PERIODE, LIMITE);

        // Assert
        assertThat(lot.elements()).usingRecursiveFieldByFieldElementComparator(Comparaisons.DECIMAUX)
                .containsExactly(siennes.vue());
    }

    @Test
    default void doitSignalerLeDepassementDesAdministrationsDeLUsager() {
        // Arrange
        UUID patient = UUID.randomUUID();
        administrer(tenant(), dose(patient, "VANCO", le(2, 8)));
        administrer(tenant(), dose(patient, "VANCO", le(2, 9)));

        // Act
        LotAdministrationsVue lot = administrations().duPatient(tenant(), patient.toString(), PERIODE, 1);

        // Assert
        assertThat(lot.depasse()).isTrue();
        assertThat(lot.elements()).hasSize(1);
    }

    @Test
    default void doitTenirUnUsagerMalFormePourAucun() {
        // Arrange
        administrer(tenant(), dose(UUID.randomUUID(), "VANCO", le(2, 8)));

        // Act
        LotAdministrationsVue lot = administrations().duPatient(tenant(), "pas-un-uuid", PERIODE, LIMITE);

        // Assert
        assertThat(lot.elements()).isEmpty();
    }

    @Test
    default void doitTenirUnUsagerAbsentPourAucun() {
        // Arrange
        administrer(tenant(), dose(UUID.randomUUID(), "VANCO", le(2, 8)));

        // Act
        LotAdministrationsVue lot = administrations().duPatient(tenant(), null, PERIODE, LIMITE);

        // Assert
        assertThat(lot.elements()).isEmpty();
    }

    @Test
    default void doitTenirLesAdministrationsDUnAutreTenantPourInvisibles() {
        // Arrange
        UUID patient = UUID.randomUUID();
        administrer(tenant(), dose(patient, "VANCO", le(2, 8)));
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        LotAdministrationsVue lot = administrations().enVigueur(autre, PERIODE, Set.of(), LIMITE);

        // Assert
        assertThat(lot.elements()).isEmpty();
        assertThat(administrations().duPatient(autre, patient.toString(), PERIODE, LIMITE).elements()).isEmpty();
    }

    @Test
    default void doitReconstituerLesPresencesDUnTransfertJusquALaSortie() {
        // Arrange
        UUID sejour = UUID.randomUUID();
        UUID patient = UUID.randomUUID();
        UUID installation = UUID.randomUUID();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        sejour(tenant(), new Sejour(sejour, patient, installation, List.of(
                new Mouvement(a, LocalDateTime.of(2026, 6, 29, 10, 0), "ADMISSION", false),
                new Mouvement(b, le(4, 14), "TRANSFERT", false), new Mouvement(b, le(8, 11), "SORTIE", false))));

        // Act
        LotPresencesVue lot = presences().presences(tenant(), PresencesUnites.Perimetre.toutes(), jours(DU, LocalDate.of(2026, 7, 10)), LIMITE);

        // Assert
        assertThat(lot.depasse()).isFalse();
        assertThat(lot.elements()).containsExactly(
                new PresenceUniteVue(sejour, patient, installation, a, le(1, 0), le(4, 14)),
                new PresenceUniteVue(sejour, patient, installation, b, le(4, 14), le(8, 11)));
    }

    @Test
    default void doitIgnorerUnMouvementAnnuleEtLaisserLaPresenceEnCours() {
        // Arrange
        UUID sejour = UUID.randomUUID();
        UUID patient = UUID.randomUUID();
        UUID installation = UUID.randomUUID();
        UUID a = UUID.randomUUID();
        sejour(tenant(), new Sejour(sejour, patient, installation, List.of(new Mouvement(a, le(1, 8), "ADMISSION", false),
                new Mouvement(UUID.randomUUID(), le(2, 8), "TRANSFERT", true))));

        // Act
        LotPresencesVue lot = presences().presences(tenant(), PresencesUnites.Perimetre.toutes(), jours(DU, AU), LIMITE);

        // Assert
        assertThat(lot.elements()).containsExactly(
                new PresenceUniteVue(sejour, patient, installation, a, le(1, 8), le(4, 0)));
    }

    @Test
    default void doitExclureLesPresencesHorsDeLaPeriode() {
        // Arrange
        UUID sejour = UUID.randomUUID();
        UUID patient = UUID.randomUUID();
        UUID installation = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        sejour(tenant(), new Sejour(sejour, patient, installation, List.of(
                new Mouvement(UUID.randomUUID(), LocalDateTime.of(2026, 6, 20, 8, 0), "ADMISSION", false),
                new Mouvement(b, LocalDateTime.of(2026, 6, 30, 12, 0), "TRANSFERT", false))));
        sejour(tenant(), new Sejour(UUID.randomUUID(), UUID.randomUUID(), installation,
                List.of(new Mouvement(b, le(4, 0), "ADMISSION", false))));
        sejour(tenant(), new Sejour(UUID.randomUUID(), UUID.randomUUID(), installation,
                List.of(new Mouvement(b, LocalDateTime.of(2026, 6, 1, 8, 0), "ADMISSION", false),
                        new Mouvement(b, LocalDateTime.of(2026, 6, 30, 8, 0), "SORTIE", false))));

        // Act
        LotPresencesVue lot = presences().presences(tenant(), PresencesUnites.Perimetre.toutes(), jours(DU, AU), LIMITE);

        // Assert
        assertThat(lot.elements()).containsExactly(
                new PresenceUniteVue(sejour, patient, installation, b, le(1, 0), le(4, 0)));
    }

    @Test
    default void doitSignalerQueLaLimiteDesPresencesEstDepassee() {
        // Arrange
        UUID installation = UUID.randomUUID();
        UUID a = UUID.randomUUID();
        sejour(tenant(), new Sejour(UUID.randomUUID(), UUID.randomUUID(), installation,
                List.of(new Mouvement(a, le(1, 8), "ADMISSION", false))));
        sejour(tenant(), new Sejour(UUID.randomUUID(), UUID.randomUUID(), installation,
                List.of(new Mouvement(a, le(2, 8), "ADMISSION", false))));

        // Act
        LotPresencesVue lot = presences().presences(tenant(), PresencesUnites.Perimetre.toutes(), jours(DU, AU), 1);

        // Assert
        assertThat(lot.depasse()).isTrue();
        assertThat(lot.elements()).hasSize(1);
    }

    @Test
    default void doitTenirLesPresencesDUnAutreTenantPourInvisibles() {
        // Arrange
        sejour(tenant(), new Sejour(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                List.of(new Mouvement(UUID.randomUUID(), le(1, 8), "ADMISSION", false))));

        // Act
        LotPresencesVue lot = presences().presences(new LocataireId(UUID.randomUUID()), PresencesUnites.Perimetre.toutes(), jours(DU, AU), LIMITE);

        // Assert
        assertThat(lot.elements()).isEmpty();
    }

    @Test
    default void doitRestreindreLesPresencesAuxUnitesDemandees() {
        // Arrange
        UUID sejour = UUID.randomUUID();
        UUID patient = UUID.randomUUID();
        UUID installation = UUID.randomUUID();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        sejour(tenant(), new Sejour(sejour, patient, installation, List.of(new Mouvement(a, le(1, 8), "ADMISSION", false),
                new Mouvement(b, le(2, 8), "TRANSFERT", false))));

        // Act
        LotPresencesVue lot = presences().presences(tenant(), PresencesUnites.Perimetre.unites(Set.of(b.toString(), "illisible")),
                jours(DU, AU), LIMITE);

        // Assert
        assertThat(lot.elements()).containsExactly(new PresenceUniteVue(sejour, patient, installation, b, le(2, 8), le(4, 0)));
    }

    @Test
    default void doitRendreChaqueAntimicrobienAvecSesDddDateesParVoieEtSaClasse() {
        // Arrange
        DddVue po = new DddVue("PO", new BigDecimal("1"), "G", LocalDate.of(2026, 1, 1));
        DddVue poRevisee = new DddVue("PO", new BigDecimal("1.5"), "G", LocalDate.of(2026, 7, 6));
        DddVue iv = new DddVue("IV", new BigDecimal("3"), "G", LocalDate.of(2026, 1, 1));
        antimicrobien(tenant(), new Antimicrobien("FOSFO", "FOS", "Fosfomycine", "J01XX01", List.of()));
        antimicrobien(tenant(), new Antimicrobien("AMOX", "AMX", "Amoxicilline", "J01CA04", List.of(poRevisee, iv, po)));

        // Act
        List<AntimicrobienDddVue> catalogue = catalogue().antimicrobiens(tenant()).elements();

        // Assert
        assertThat(catalogue).usingRecursiveFieldByFieldElementComparator(Comparaisons.DECIMAUX).containsExactly(
                new AntimicrobienDddVue("AMOX", "AMX", Map.of("fr-CA", "Amoxicilline"), "J01CA04", "J01CA", List.of(iv, po, poRevisee)),
                new AntimicrobienDddVue("FOSFO", "FOS", Map.of("fr-CA", "Fosfomycine"), "J01XX01", "J01XX", List.of()));
    }

    @Test
    default void doitTenirLeCatalogueDUnAutreTenantPourInvisible() {
        // Arrange
        antimicrobien(tenant(), new Antimicrobien("AMOX", "AMX", "Amoxicilline", "J01CA04", List.of()));

        // Act
        List<AntimicrobienDddVue> catalogue = catalogue().antimicrobiens(new LocataireId(UUID.randomUUID())).elements();

        // Assert
        assertThat(catalogue).isEmpty();
    }

    @Test
    default void doitRendreLesInstallationsEtLeursUnitesTrieesParCode() {
        // Arrange
        UUID h1 = UUID.randomUUID();
        UUID h2 = UUID.randomUUID();
        UniteVue a = new UniteVue(UUID.randomUUID(), h1, "A", "Unité A");
        UniteVue b = new UniteVue(UUID.randomUUID(), h1, "B", "Unité B");
        installation(tenant(), new Installation(h2, "H2", "Hôpital 2", List.of()));
        installation(tenant(), new Installation(h1, "H1", "Hôpital 1", List.of(b, a)));

        // Act
        List<InstallationVue> installations = structure().installations(tenant());

        // Assert
        assertThat(installations).extracting(InstallationVue::id, InstallationVue::code, InstallationVue::nom)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(h1, "H1", "Hôpital 1"),
                        org.assertj.core.groups.Tuple.tuple(h2, "H2", "Hôpital 2"));
        assertThat(structure().unites(tenant())).containsExactly(a, b);
    }

    @Test
    default void doitTenirLaStructureDUnAutreTenantPourInvisible() {
        // Arrange
        UUID h1 = UUID.randomUUID();
        installation(tenant(), new Installation(h1, "H1", "Hôpital 1", List.of(new UniteVue(UUID.randomUUID(), h1, "A", "A"))));
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        List<InstallationVue> installations = structure().installations(autre);

        // Assert
        assertThat(installations).isEmpty();
        assertThat(structure().unites(autre)).isEmpty();
    }

    @Test
    default void doitNeRendreQueLesInstallationsEtLesUnitesDesIdentifiantsDemandes() {
        // Arrange
        UUID h1 = UUID.randomUUID();
        UUID h2 = UUID.randomUUID();
        UniteVue a = new UniteVue(UUID.randomUUID(), h1, "A", "Unité A");
        UniteVue b = new UniteVue(UUID.randomUUID(), h1, "B", "Unité B");
        UniteVue c = new UniteVue(UUID.randomUUID(), h2, "C", "Unité C");
        installation(tenant(), new Installation(h2, "H2", "Hôpital 2", List.of(c)));
        installation(tenant(), new Installation(h1, "H1", "Hôpital 1", List.of(b, a)));

        // Act
        List<InstallationVue> installations = structure().installations(tenant(), Set.of(h2, UUID.randomUUID()));

        // Assert
        assertThat(installations).extracting(InstallationVue::id, InstallationVue::code)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(h2, "H2"));
        assertThat(structure().unites(tenant(), Set.of(c.id(), a.id(), UUID.randomUUID()))).containsExactly(a, c);
        assertThat(structure().installations(tenant(), Set.of())).isEmpty();
        assertThat(structure().unites(tenant(), Set.of())).isEmpty();
    }

    @Test
    default void doitTenirLesIdentifiantsDUnAutreTenantPourInconnus() {
        // Arrange
        UUID h1 = UUID.randomUUID();
        UniteVue a = new UniteVue(UUID.randomUUID(), h1, "A", "Unité A");
        installation(tenant(), new Installation(h1, "H1", "Hôpital 1", List.of(a)));
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        List<InstallationVue> installations = structure().installations(autre, Set.of(h1));

        // Assert
        assertThat(installations).isEmpty();
        assertThat(structure().unites(autre, Set.of(a.id()))).isEmpty();
    }

    @Test
    default void doitRetrouverUneInstallationParSonIdentifiantEtUneUniteParSonCode() {
        // Arrange
        UUID h1 = UUID.randomUUID();
        UniteVue a = new UniteVue(UUID.randomUUID(), h1, "A", "Unité A");
        installation(tenant(), new Installation(h1, "H1", "Hôpital 1", List.of(a)));

        // Act
        Optional<InstallationVue> installation = structure().installation(tenant(), h1.toString());

        // Assert
        assertThat(installation).map(InstallationVue::code).contains("H1");
        assertThat(structure().unite(tenant(), h1.toString(), "A")).contains(a);
        assertThat(structure().unite(tenant(), h1.toString(), "Z")).isEmpty();
    }

    @Test
    default void doitTenirUnIdentifiantMalFormeOuDUnAutreTenantPourAucuneInstallation() {
        // Arrange
        UUID h1 = UUID.randomUUID();
        installation(tenant(), new Installation(h1, "H1", "Hôpital 1", List.of(new UniteVue(UUID.randomUUID(), h1, "A", "A"))));
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        Optional<InstallationVue> ailleurs = structure().installation(autre, h1.toString());

        // Assert
        assertThat(ailleurs).isEmpty();
        assertThat(structure().installation(tenant(), "illisible")).isEmpty();
        assertThat(structure().unite(autre, h1.toString(), "A")).isEmpty();
        assertThat(structure().unite(tenant(), "illisible", "A")).isEmpty();
    }
}
