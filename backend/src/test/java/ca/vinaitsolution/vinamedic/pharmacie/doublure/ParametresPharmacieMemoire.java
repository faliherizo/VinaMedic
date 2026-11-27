package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;

import java.util.HashMap;
import java.util.Map;

/** Doublure des paramètres de la pharmacie ; même contrat que l'adaptateur JPA (ParametresPharmacieContrat). */
public final class ParametresPharmacieMemoire implements ParametresPharmacieRepository {

    private final Map<LocataireId, ParametresPharmacie> enregistres = new HashMap<>();

    @Override
    public ParametresPharmacie charger(LocataireId locataire) {
        ParametresPharmacie courants = enregistres.getOrDefault(locataire, ParametresPharmacie.initiaux(locataire));
        return new ParametresPharmacie(locataire, courants.designation(), courants.revision());
    }

    @Override
    public void enregistrer(ParametresPharmacie parametres, VersionAgregat versionLue) {
        ParametresPharmacie courants = charger(parametres.locataire());
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        enregistres.put(parametres.locataire(), new ParametresPharmacie(parametres.locataire(), parametres.designation(),
                parametres.revision()));
    }
}
