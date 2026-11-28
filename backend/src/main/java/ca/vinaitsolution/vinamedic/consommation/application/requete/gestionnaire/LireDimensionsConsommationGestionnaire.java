package ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.consommation.application.mappeur.ConsommationVueMappeur;
import ca.vinaitsolution.vinamedic.consommation.application.requete.LireDimensionsConsommationRequete;
import ca.vinaitsolution.vinamedic.consommation.application.vue.DimensionsConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.InstallationDimensionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LieuConsommationVue;
import ca.vinaitsolution.vinamedic.organisation.application.port.StructureInstallations;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Valeurs proposées aux filtres de la consommation : structure du tenant (installations, unités), molécules du référentiel, leurs
 * classes ATC et les voies de leurs DDD — toutes des données du tenant, aucune liste du logiciel (ADR 0005).
 */
public class LireDimensionsConsommationGestionnaire {

    private final CatalogueDdd catalogue;
    private final StructureInstallations structure;

    public LireDimensionsConsommationGestionnaire(CatalogueDdd catalogue, StructureInstallations structure) {
        this.catalogue = catalogue;
        this.structure = structure;
    }

    /** Référentiels bornés par leurs ports (200 installations, 5 000 molécules). */
    @ReferentielBorne
    public DimensionsConsommationVue traiter(LireDimensionsConsommationRequete requete) {
        List<AntimicrobienDddVue> antimicrobiens = catalogue.antimicrobiens(requete.locataire());
        List<InstallationDimensionVue> installations = structure.installations(requete.locataire()).stream()
                .map(installation -> new InstallationDimensionVue(installation.id(), installation.code(), installation.nom(),
                        installation.unites().stream().map(unite -> new LieuConsommationVue(unite.id(),
                                Optional.of(unite.code()), Optional.of(unite.nom()))).toList())).toList();
        return new DimensionsConsommationVue(installations,
                antimicrobiens.stream().map(ConsommationVueMappeur::molecule).toList(),
                antimicrobiens.stream().map(AntimicrobienDddVue::classeAtc).filter(Objects::nonNull).distinct().sorted().toList(),
                antimicrobiens.stream().flatMap(antimicrobien -> antimicrobien.ddd().stream()).map(DddVue::voie).distinct()
                        .sorted().toList());
    }
}
