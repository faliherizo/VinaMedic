package ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.LireParametresLaboratoireRequete;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ParametresLaboratoireVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ParametresLaboratoireRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;

/** Paramètres du laboratoire et catalogues du tenant proposés au choix (référentiel borné, ≤ 200). */
public class LireParametresLaboratoireGestionnaire {

    private final ParametresLaboratoireRepository parametres;
    private final ValeursCatalogue catalogues;

    public LireParametresLaboratoireGestionnaire(ParametresLaboratoireRepository parametres, ValeursCatalogue catalogues) {
        this.parametres = parametres;
        this.catalogues = catalogues;
    }

    @ReferentielBorne
    public ParametresLaboratoireVue traiter(LireParametresLaboratoireRequete requete) {
        ParametresLaboratoire.Designation designation = parametres.charger(requete.locataire()).designation();
        return new ParametresLaboratoireVue(designation.specimens().map(CatalogueRef::valeur),
                designation.organismes().map(CatalogueRef::valeur), designation.codes().codes(),
                catalogues.catalogues(requete.locataire()));
    }
}
