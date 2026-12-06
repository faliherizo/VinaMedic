package ca.vinaitsolution.vinamedic.consommation.application;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.doublure.ConversionUnitesContrat;
import ca.vinaitsolution.vinamedic.consommation.doublure.ConversionUnitesMemoire;
import ca.vinaitsolution.vinamedic.consommation.doublure.SourcesConsommationMemoire;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPopulationVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Petit jeu commun aux essais d'application : installation H1 (unités A et B, identifiants choisis pour que l'ordre des UUID
 * contredise celui des codes), deux molécules du référentiel (PIP-TAZO J01CR05 IV 14 g, CEFTRI J01DD04 IV 2 g), MG → G = 0,001.
 */
final class SourcesApplication {

    static final LocataireId TENANT = new LocataireId(UUID.fromString("00000000-0000-4000-8000-0000000c0507"));
    static final UUID H1 = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    static final UUID UNITE_A = UUID.fromString("ffffffff-0000-4000-8000-00000000000a");
    static final UUID UNITE_B = UUID.fromString("00000000-0000-4000-8000-00000000000b");
    static final UUID P1 = UUID.fromString("00000000-0000-4000-8000-0000000000f1");
    static final UUID P2 = UUID.fromString("00000000-0000-4000-8000-0000000000f2");
    static final LocalDate DU = LocalDate.of(2026, 7, 1);
    static final LocalDate AU = LocalDate.of(2026, 7, 10);

    private SourcesApplication() {
    }

    /** P1 dans A du 1er au 6 juillet (5 jours), puis dans B jusqu'à la fin (5 jours) ; P2 dans B toute la période (10 jours). */
    static SourcesConsommationMemoire sources() {
        SourcesConsommationMemoire sources = new SourcesConsommationMemoire();
        sources.installation(TENANT, new InstallationVue(H1, "H1", "Hôpital 1", LocalDate.of(2020, 1, 1), Optional.empty(), true,
                Optional.empty()), List.of(new UniteVue(UNITE_B, H1, "B", "Unité B"), new UniteVue(UNITE_A, H1, "A", "Unité A")));
        sources.antimicrobien(TENANT, new AntimicrobienDddVue("PIP-TAZO", "P/T", Map.of("fr-CA", "Pipéracilline-tazobactam"),
                "J01CR05", "J01CR", List.of(new DddVue("IV", new BigDecimal("14"), "G", LocalDate.of(2020, 1, 1)))));
        sources.antimicrobien(TENANT, new AntimicrobienDddVue("CEFTRI", "CRO", Map.of("fr-CA", "Ceftriaxone"), "J01DD04",
                "J01DD", List.of(new DddVue("IV", new BigDecimal("2"), "G", LocalDate.of(2020, 1, 1)))));
        UUID sejour1 = UUID.fromString("00000000-0000-4000-8000-0000000005e1");
        sources.presence(TENANT, new PresenceUniteVue(sejour1, P1, H1, UNITE_A, LocalDateTime.of(2026, 7, 1, 8, 0),
                LocalDateTime.of(2026, 7, 6, 10, 0)));
        sources.presence(TENANT, new PresenceUniteVue(sejour1, P1, H1, UNITE_B, LocalDateTime.of(2026, 7, 6, 10, 0),
                LocalDateTime.MAX));
        sources.presence(TENANT, new PresenceUniteVue(UUID.fromString("00000000-0000-4000-8000-0000000005e2"), P2, H1, UNITE_B,
                LocalDateTime.of(2026, 6, 20, 8, 0), LocalDateTime.MAX));
        return sources;
    }

    /** Administration IV en grammes ; {@code produit} : « CODE QUANTITÉ » (ex. « PIP-TAZO 4 »). */
    static void administrer(SourcesConsommationMemoire sources, UUID patient, String produit, String instant) {
        LocalDateTime moment = LocalDateTime.parse(instant);
        String[] parties = produit.split(" ");
        sources.administrer(TENANT, new AdministrationPopulationVue(patient, Optional.empty(), parties[0], new BigDecimal(parties[1]),
                "G", "IV", moment, moment.toLocalDate(), Optional.empty()));
    }

    static ConversionUnitesMemoire conversions() {
        ConversionUnitesMemoire conversions = new ConversionUnitesMemoire();
        conversions.ajouter(ConversionUnitesContrat.conversion(TENANT, "MG", "G", "0.001"));
        return conversions;
    }

    static CriteresConsommationVue criteres(List<String> axes) {
        return new CriteresConsommationVue(DU, AU, Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), axes, Set.of());
    }
}
