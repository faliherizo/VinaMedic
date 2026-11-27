package ca.vinaitsolution.vinamedic.patient.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.patient.application.port.InstallationsPatient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.InstallationRef;
import org.springframework.stereotype.Component;

/** Couche anticorruption : le port publié du module organisation, réduit à ce dont le module patient a besoin. */
@Component
public class InstallationsOrganisationAdaptateur implements InstallationsPatient {

    private final RepertoireInstallations repertoire;

    public InstallationsOrganisationAdaptateur(RepertoireInstallations repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    public boolean estActive(LocataireId locataire, InstallationRef installation) {
        return repertoire.installation(locataire, installation.valeur().toString())
                .map(InstallationVue::estActive).orElse(false);
    }
}
