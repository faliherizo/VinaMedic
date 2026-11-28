package ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.LireParametresCumulRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ParametresCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.ParametresCumulRepository;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.List;

/** Paramètres de l'antibiogramme cumulé en vigueur et spécimens proposés (catalogue des spécimens du laboratoire). */
public class LireParametresCumulGestionnaire {

    private final ParametresCumulRepository parametres;
    private final CataloguesLaboratoire laboratoire;
    private final ValeursCatalogue catalogues;

    public LireParametresCumulGestionnaire(ParametresCumulRepository parametres, CataloguesLaboratoire laboratoire,
                                           ValeursCatalogue catalogues) {
        this.parametres = parametres;
        this.laboratoire = laboratoire;
        this.catalogues = catalogues;
    }

    @ReferentielBorne
    public ParametresCumulVue traiter(LireParametresCumulRequete requete) {
        ParametresCumul enVigueur = parametres.charger(requete.locataire());
        List<ValeurCatalogueVue> specimens = laboratoire.catalogueSpecimens(requete.locataire())
                .map(catalogue -> catalogues.valeurs(requete.locataire(), catalogue)).orElse(List.of());
        return new ParametresCumulVue(enVigueur.definition().seuil().valeur(),
                List.copyOf(enVigueur.definition().specimensDepistage()), enVigueur.revision().version().numero(), specimens);
    }
}
