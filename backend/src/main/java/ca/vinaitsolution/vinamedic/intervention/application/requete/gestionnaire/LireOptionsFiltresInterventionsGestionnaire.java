package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.intervention.application.requete.LireOptionsFiltresInterventionsRequete;
import ca.vinaitsolution.vinamedic.intervention.application.vue.OptionsFiltresInterventionsVue;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Choix des filtres de la liste des interventions (VM-26, CA-7) : unités du tenant, par installation puis code, avec le nom de leur
 * installation (référentiel borné à {@value ReferentielBorne#MAXIMUM} installations). Types et résultats : catalogues du tenant.
 */
public class LireOptionsFiltresInterventionsGestionnaire {

    private final RepertoireInstallations structure;

    public LireOptionsFiltresInterventionsGestionnaire(RepertoireInstallations structure) {
        this.structure = structure;
    }

    @ReferentielBorne
    public OptionsFiltresInterventionsVue traiter(LireOptionsFiltresInterventionsRequete requete) {
        Map<UUID, String> installations = structure.installations(requete.locataire()).stream()
                .collect(Collectors.toMap(InstallationVue::id, InstallationVue::nom, (premier, second) -> premier));
        return new OptionsFiltresInterventionsVue(structure.unites(requete.locataire()).stream()
                .map(unite -> new OptionsFiltresInterventionsVue.UniteVue(unite.id(), unite.nom(), unite.installationId(),
                        installations.getOrDefault(unite.installationId(), ""))).toList());
    }
}
