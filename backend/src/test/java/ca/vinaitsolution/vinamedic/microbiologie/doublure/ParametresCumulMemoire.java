package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.ParametresCumulRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Doublure des paramètres de l'antibiogramme cumulé : versions en ajout seul par tenant, même contrat que l'adaptateur. */
public final class ParametresCumulMemoire implements ParametresCumulRepository {

    private final Map<LocataireId, List<ParametresCumul>> versions = new HashMap<>();

    @Override
    public ParametresCumul charger(LocataireId locataire) {
        List<ParametresCumul> enregistrees = versions.getOrDefault(locataire, List.of());
        return enregistrees.isEmpty() ? ParametresCumul.initiaux(locataire) : copie(enregistrees.getLast());
    }

    @Override
    public void enregistrer(ParametresCumul parametres, VersionAgregat versionLue) {
        ParametresCumul courants = charger(parametres.locataire());
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        versions.computeIfAbsent(parametres.locataire(), cle -> new ArrayList<>()).add(copie(parametres));
    }

    /** Nombre de versions enregistrées pour ce tenant, pour les essais. */
    public int nombreDeVersions(LocataireId locataire) {
        return versions.getOrDefault(locataire, List.of()).size();
    }

    private static ParametresCumul copie(ParametresCumul parametres) {
        return new ParametresCumul(parametres.locataire(), parametres.definition(), parametres.revision());
    }
}
