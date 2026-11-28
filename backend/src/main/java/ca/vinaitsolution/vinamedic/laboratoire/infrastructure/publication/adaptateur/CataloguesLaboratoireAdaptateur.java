package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ParametresLaboratoireRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Implémente le port publié depuis les paramètres du laboratoire du tenant. */
@Component
public class CataloguesLaboratoireAdaptateur implements CataloguesLaboratoire {

    private final ParametresLaboratoireRepository parametres;

    public CataloguesLaboratoireAdaptateur(ParametresLaboratoireRepository parametres) {
        this.parametres = parametres;
    }

    @Override
    public Optional<String> catalogueOrganismes(LocataireId locataire) {
        return parametres.charger(locataire).designation().organismes().map(catalogue -> catalogue.valeur().toString());
    }

    @Override
    public Optional<String> catalogueSpecimens(LocataireId locataire) {
        return parametres.charger(locataire).designation().specimens().map(catalogue -> catalogue.valeur().toString());
    }

    @Override
    public List<String> codesObservationOrganisme(LocataireId locataire) {
        return parametres.charger(locataire).designation().codes().codes();
    }
}
