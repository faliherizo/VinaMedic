package ca.vinaitsolution.vinamedic.suivi.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Structure d'un tenant réduite aux installations et unités lues par les listes de travail (VM-09). Comme l'adaptateur (contrat de
 * {@code RepertoireInstallations}, VM-14b) : un autre tenant n'y voit rien, un identifiant mal formé ne désigne aucune installation.
 */
public final class StructureMemoire implements RepertoireInstallations {

    private final LocataireId tenant;
    private final List<InstallationVue> installations = new ArrayList<>();
    private final List<UniteVue> unites = new ArrayList<>();

    public StructureMemoire(LocataireId tenant) {
        this.tenant = tenant;
    }

    /** Ajoute une installation et une unité ; rend l'unité. */
    public UniteVue unite(String nomInstallation, String nomUnite) {
        InstallationVue installation = new InstallationVue(UUID.randomUUID(), nomInstallation.substring(0, 3), nomInstallation,
                LocalDate.parse("2020-01-01"), Optional.empty(), true, Optional.empty());
        installations.add(installation);
        UniteVue unite = new UniteVue(UUID.randomUUID(), installation.id(), nomUnite.substring(0, 3), nomUnite);
        unites.add(unite);
        return unite;
    }

    @Override
    public Optional<InstallationVue> installation(LocataireId locataire, String installationId) {
        return installations(locataire).stream().filter(installation -> installation.id().toString().equals(installationId)).findFirst();
    }

    @Override
    public Optional<UniteVue> unite(LocataireId locataire, String installationId, String codeUnite) {
        return unites(locataire).stream().filter(unite -> unite.installationId().toString().equals(installationId)
                && unite.code().equals(codeUnite)).findFirst();
    }

    @Override
    public List<InstallationVue> installations(LocataireId locataire) {
        return tenant.equals(locataire) ? List.copyOf(installations) : List.of();
    }

    @Override
    public List<UniteVue> unites(LocataireId locataire) {
        return tenant.equals(locataire) ? List.copyOf(unites) : List.of();
    }
}
