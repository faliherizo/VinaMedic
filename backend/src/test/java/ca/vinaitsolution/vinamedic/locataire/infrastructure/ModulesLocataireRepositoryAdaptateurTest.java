package ca.vinaitsolution.vinamedic.locataire.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.locataire.application.port.ModulesLocataireLecture;
import ca.vinaitsolution.vinamedic.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinamedic.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinamedic.locataire.doublure.ModulesLocataireContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des modules désactivés contre PostgreSQL (portée plateforme), et lecture dans la portée du tenant lui-même. */
class ModulesLocataireRepositoryAdaptateurTest extends IntegrationPostgres implements ModulesLocataireContrat {

    @Autowired
    private ModulesLocataireRepository modules;

    @Autowired
    private ModulesLocataireLecture lecture;

    @Autowired
    private ModulesInactifs inactifs;

    @Override
    public ModulesLocataireRepository modules() {
        return modules;
    }

    @Override
    public ModulesLocataireLecture lecture() {
        return lecture;
    }

    @Override
    public LocataireId tenantInscrit() {
        UUID locataire = UUID.randomUUID();
        Jetons.inscrire(locataire);
        return new LocataireId(locataire);
    }

    @Test
    void doitLireLesModulesDesactivesDansLaPorteeDuTenant() {
        // Arrange
        LocataireId locataire = tenantInscrit();
        modules.enregistrer(new ModulesLocataire(locataire, Set.of(new CodeModule("alerte"))));

        // Act
        Set<String> lus = inactifs.modulesInactifs(locataire);

        // Assert
        assertThat(lus).containsExactly("alerte");
        assertThat(inactifs.modulesInactifs(new LocataireId(UUID.randomUUID()))).isEmpty();
    }
}
