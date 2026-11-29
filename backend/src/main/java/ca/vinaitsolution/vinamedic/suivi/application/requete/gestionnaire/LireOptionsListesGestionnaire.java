package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireOptionsListesRequete;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.vue.OptionsListesVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Choix de la création d'une liste (CA-1) : unités du tenant dans la portée de l'utilisateur (avec leur installation) et
 * spécialités des séjours en cours, traduites ; sans parcours actif, aucune spécialité. Deux référentiels bornés à 200.
 */
public class LireOptionsListesGestionnaire {

    static final String PARCOURS = "parcours";

    private final PorteeListes portee;
    private final SejoursEnCours sejours;
    private final ModulesInactifs modules;

    public LireOptionsListesGestionnaire(PorteeListes portee, SejoursEnCours sejours, ModulesInactifs modules) {
        this.portee = portee;
        this.sejours = sejours;
        this.modules = modules;
    }

    @ReferentielBorne
    public OptionsListesVue traiter(LireOptionsListesRequete requete) {
        Map<UUID, String> installations = portee.structure().installations(requete.locataire()).stream()
                .collect(Collectors.toMap(InstallationVue::id, InstallationVue::nom, (premier, second) -> premier));
        List<OptionsListesVue.UniteVue> unites = portee.unitesAutorisees(requete.locataire()).stream()
                .map(unite -> new OptionsListesVue.UniteVue(unite.id(), unite.nom(), unite.installationId(),
                        installations.getOrDefault(unite.installationId(), ""))).toList();
        List<UsagerListeVue.CodeVue> specialites = modules.modulesInactifs(requete.locataire()).contains(PARCOURS) ? List.of()
                : sejours.specialitesEnCours(requete.locataire()).stream()
                .map(code -> new UsagerListeVue.CodeVue(code.code(), code.libelles())).toList();
        return new OptionsListesVue(unites, specialites);
    }
}
