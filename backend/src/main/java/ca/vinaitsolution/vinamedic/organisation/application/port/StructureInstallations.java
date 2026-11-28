package ca.vinaitsolution.vinamedic.organisation.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationStructureVue;

import java.util.List;

/** Port publié aux autres modules (VM-07) : installations du tenant et leurs unités, triées par code, en deux lectures. */
public interface StructureInstallations {

    @ReferentielBorne
    List<InstallationStructureVue> installations(LocataireId locataire);
}
