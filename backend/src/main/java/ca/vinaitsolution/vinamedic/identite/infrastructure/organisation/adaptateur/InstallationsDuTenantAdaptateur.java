package ca.vinaitsolution.vinamedic.identite.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.InstallationsDuTenant;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import org.springframework.stereotype.Component;

/** Couche anticorruption vers le port publié du module organisation. */
@Component
public class InstallationsDuTenantAdaptateur implements InstallationsDuTenant {

    private final RepertoireInstallations repertoire;

    public InstallationsDuTenantAdaptateur(RepertoireInstallations repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    public boolean estActive(LocataireId locataire, String installationId) {
        return repertoire.installation(locataire, installationId).map(InstallationVue::estActive).orElse(false);
    }
}
