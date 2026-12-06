package ca.vinaitsolution.vinamedic.organisation.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.UniteId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Implémente le port publié aux autres modules ; « active » s'évalue au jour de l'horloge de la plateforme. */
@Component
public class RepertoireInstallationsAdaptateur implements RepertoireInstallations {

    private final InstallationLecture installations;
    private final Horloge horloge;

    public RepertoireInstallationsAdaptateur(InstallationLecture installations, Horloge horloge) {
        this.installations = installations;
        this.horloge = horloge;
    }

    @Override
    public Optional<InstallationVue> installation(LocataireId locataire, String installationId) {
        return identifiant(installationId).flatMap(id -> installations.parIdentifiant(locataire, id, horloge.aujourdhui()));
    }

    @Override
    public Optional<UniteVue> unite(LocataireId locataire, String installationId, String codeUnite) {
        return identifiant(installationId).flatMap(id -> installations.unites(locataire, id).stream()
                .filter(unite -> unite.code().equals(codeUnite)).findFirst());
    }

    /** Un identifiant mal formé ne désigne aucune installation (contrat du port, VM-14b) : vide, jamais une exception. */
    private static Optional<InstallationId> identifiant(String texte) {
        try {
            return Optional.of(new InstallationId(UUID.fromString(texte)));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }

    @Override
    public List<InstallationVue> installations(LocataireId locataire) {
        return installations.lister(locataire, horloge.aujourdhui());
    }

    /** Une lecture bornée par installation : le tenant en compte quelques dizaines (référentiel borné à 200). */
    @Override
    public List<UniteVue> unites(LocataireId locataire) {
        return installations(locataire).stream()
                .flatMap(installation -> installations.unites(locataire, new InstallationId(installation.id())).stream()).toList();
    }

    /** Une seule lecture, quel que soit le nombre d'identifiants (VM-27). */
    @Override
    public List<InstallationVue> installations(LocataireId locataire, Set<UUID> ids) {
        return installations.parIdentifiants(locataire, ids.stream().map(InstallationId::new).collect(Collectors.toSet()),
                horloge.aujourdhui());
    }

    /** Une seule lecture, quel que soit le nombre d'identifiants (VM-27). */
    @Override
    public List<UniteVue> unites(LocataireId locataire, Set<UUID> ids) {
        return installations.unitesParIdentifiants(locataire, ids.stream().map(UniteId::new).collect(Collectors.toSet()));
    }
}
