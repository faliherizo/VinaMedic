package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.decision.application.port.RegleLecture;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireOptionsFiltresAlertesRequete;
import ca.vinaitsolution.vinamedic.decision.application.service.UnitesAutorisees;
import ca.vinaitsolution.vinamedic.decision.application.vue.OptionsFiltresAlertesVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Choix des filtres de la liste des alertes (VM-26, CA-7) : unités de la portée de l'utilisateur (par installation puis code) avec le
 * nom de leur installation, et règles par code. Deux référentiels bornés à {@value ReferentielBorne#MAXIMUM}.
 */
public class LireOptionsFiltresAlertesGestionnaire {

    private final UnitesAutorisees unites;
    private final RegleLecture regles;

    public LireOptionsFiltresAlertesGestionnaire(UnitesAutorisees unites, RegleLecture regles) {
        this.unites = unites;
        this.regles = regles;
    }

    @ReferentielBorne
    public OptionsFiltresAlertesVue traiter(LireOptionsFiltresAlertesRequete requete) {
        Map<UUID, String> installations = unites.structure().installations(requete.locataire()).stream()
                .collect(Collectors.toMap(InstallationVue::id, InstallationVue::nom, (premier, second) -> premier));
        return new OptionsFiltresAlertesVue(unites.proposees(requete.locataire()).stream()
                .map(unite -> new OptionsFiltresAlertesVue.UniteVue(unite.id(), unite.nom(), unite.installationId(),
                        installations.getOrDefault(unite.installationId(), ""))).toList(), regles.codes(requete.locataire()));
    }
}
