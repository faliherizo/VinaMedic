package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;

import java.util.HashMap;
import java.util.Map;

/** Doublure des paramètres de la pharmacie ; même contrat que l'adaptateur JPA (ParametresPharmacieContrat). */
public final class ParametresPharmacieMemoire implements ParametresPharmacieRepository {

    private final Map<LocataireId, ParametresPharmacie.Designation> designations = new HashMap<>();

    @Override
    public ParametresPharmacie charger(LocataireId locataire) {
        return new ParametresPharmacie(locataire, designations.getOrDefault(locataire, ParametresPharmacie.Designation.AUCUNE));
    }

    @Override
    public void enregistrer(ParametresPharmacie parametres) {
        designations.put(parametres.locataire(), parametres.designation());
    }
}
