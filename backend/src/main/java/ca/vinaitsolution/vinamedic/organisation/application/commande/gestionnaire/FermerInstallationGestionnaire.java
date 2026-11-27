package ca.vinaitsolution.vinamedic.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.organisation.application.commande.FermerInstallationCommande;
import ca.vinaitsolution.vinamedic.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinamedic.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinamedic.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.PermissionOrganisation;

public class FermerInstallationGestionnaire {

    private final InstallationRepository installations;
    private final PorteeUtilisateur portee;

    public FermerInstallationGestionnaire(InstallationRepository installations, PorteeUtilisateur portee) {
        this.installations = installations;
        this.portee = portee;
    }

    @ModificationConfiguration(domaine = "organisation.installation.fermer", objet = "installation")
    public void traiter(FermerInstallationCommande commande) {
        Installation installation = installations.charger(commande.locataire(), commande.installation())
                .filter(trouvee -> portee.autorise(PermissionOrganisation.ADMINISTRER.code(), trouvee.id().valeur().toString()))
                .orElseThrow(InstallationIntrouvable::new);
        installation.fermer(commande.date());
        installations.mettreAJour(installation);
    }
}
