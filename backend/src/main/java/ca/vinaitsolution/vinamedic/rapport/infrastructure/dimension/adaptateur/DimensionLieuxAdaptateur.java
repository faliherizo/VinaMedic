package ca.vinaitsolution.vinamedic.rapport.infrastructure.dimension.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.ValeursDimension;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ValeurFiltreVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Installations et unités du tenant (organisation) ; une unité est précédée de son installation (VM-15b). */
@Component
public class DimensionLieuxAdaptateur implements ValeursDimension {

    private final RepertoireInstallations structure;

    public DimensionLieuxAdaptateur(RepertoireInstallations structure) {
        this.structure = structure;
    }

    @Override
    public Set<String> dimensions() {
        return Set.of("installations", "unites");
    }

    @Override
    public List<ValeurFiltreVue> valeurs(LocataireId locataire, String dimension) {
        List<InstallationVue> installations = structure.installations(locataire);
        if ("installations".equals(dimension)) {
            return installations.stream().map(installation -> new ValeurFiltreVue(installation.id().toString(),
                    Map.of("fr-CA", installation.nom()))).toList();
        }
        Map<UUID, String> noms = installations.stream().collect(Collectors.toMap(InstallationVue::id, InstallationVue::nom));
        Function<UUID, String> installation = id -> noms.getOrDefault(id, "");
        return structure.unites(locataire).stream().map(unite -> new ValeurFiltreVue(unite.id().toString(), Map.of("fr-CA",
                (installation.apply(unite.installationId()) + " — " + unite.nom()).replaceFirst("^ — ", "")))).toList();
    }
}
