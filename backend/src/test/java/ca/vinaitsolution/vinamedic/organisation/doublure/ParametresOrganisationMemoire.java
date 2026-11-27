package ca.vinaitsolution.vinamedic.organisation.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinamedic.organisation.domaine.port.ParametresOrganisationRepository;

import java.util.HashMap;
import java.util.Map;

/** Doublure des paramètres ; mêmes garanties que l'adaptateur JDBC (suite de contrat). */
public final class ParametresOrganisationMemoire implements ParametresOrganisationRepository {

    private final Map<LocataireId, ParametresOrganisation> parametres = new HashMap<>();

    @Override
    public ParametresOrganisation charger(LocataireId locataire) {
        ParametresOrganisation trouves = parametres.get(locataire);
        return trouves == null ? ParametresOrganisation.initiaux(locataire)
                : new ParametresOrganisation(locataire, trouves.catalogueTypes());
    }

    @Override
    public void enregistrer(ParametresOrganisation enregistres) {
        parametres.put(enregistres.locataire(),
                new ParametresOrganisation(enregistres.locataire(), enregistres.catalogueTypes()));
    }
}
