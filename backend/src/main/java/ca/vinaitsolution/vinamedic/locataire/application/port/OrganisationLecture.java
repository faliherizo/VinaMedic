package ca.vinaitsolution.vinamedic.locataire.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.annotation.RegistrePlateforme;
import ca.vinaitsolution.vinamedic.locataire.application.vue.OrganisationListeeVue;
import ca.vinaitsolution.vinamedic.locataire.application.vue.OrganisationVue;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.CodeLocataire;

import java.util.List;
import java.util.Optional;

/** Organisation ouverte à la connexion (tenant actif, fournisseur actif), par son code. */
@RegistrePlateforme
public interface OrganisationLecture {

    Optional<OrganisationVue> parCode(CodeLocataire code);

    /** Organisations que l'éditeur a rendues visibles dans la liste (masquées par défaut), au plus {@link ReferentielBorne#MAXIMUM}. */
    @ReferentielBorne
    List<OrganisationListeeVue> visibles();
}
