package ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.mappeur.ConsommationVueMappeur;
import ca.vinaitsolution.vinamedic.consommation.application.requete.LireDimensionsConsommationRequete;
import ca.vinaitsolution.vinamedic.consommation.application.vue.DimensionsConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.InstallationDimensionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LieuConsommationVue;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Valeurs proposées aux filtres de la consommation : structure du tenant (installations, unités), molécules du référentiel, leurs
 * classes ATC et les voies de leurs DDD — toutes des données du tenant, aucune liste du logiciel (ADR 0005).
 */
public class LireDimensionsConsommationGestionnaire {

    private final CatalogueDdd catalogue;
    private final RepertoireInstallations structure;

    public LireDimensionsConsommationGestionnaire(CatalogueDdd catalogue, RepertoireInstallations structure) {
        this.catalogue = catalogue;
        this.structure = structure;
    }

    /** Référentiels bornés par leurs ports : refus au-delà, jamais tronqué (ADR 0050). */
    @LectureComposeeBornee(borne = "≤ 200 installations et leurs unités, ≤ 5 000 molécules et leurs DDD")
    public DimensionsConsommationVue traiter(LireDimensionsConsommationRequete requete) {
        List<AntimicrobienDddVue> antimicrobiens = CalculerConsommationGestionnaire.catalogue(
                catalogue.antimicrobiens(requete.locataire()));
        return new DimensionsConsommationVue(installations(requete.locataire()),
                antimicrobiens.stream().map(ConsommationVueMappeur::molecule).toList(),
                antimicrobiens.stream().map(AntimicrobienDddVue::classeAtc).filter(Objects::nonNull).distinct().sorted().toList(),
                antimicrobiens.stream().flatMap(antimicrobien -> antimicrobien.ddd().stream()).map(DddVue::voie).distinct()
                        .sorted().toList());
    }

    private List<InstallationDimensionVue> installations(LocataireId locataire) {
        Map<UUID, List<UniteVue>> unites = structure.unites(locataire).stream()
                .collect(Collectors.groupingBy(UniteVue::installationId));
        return structure.installations(locataire).stream().map(installation -> new InstallationDimensionVue(installation.id(),
                installation.code(), installation.nom(), unites.getOrDefault(installation.id(), List.of()).stream()
                .map(unite -> new LieuConsommationVue(unite.id(), Optional.of(unite.code()), Optional.of(unite.nom()))).toList()))
                .toList();
    }
}
