package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.util.List;
import java.util.Optional;

/**
 * Filtres répétables et page de {@code GET /api/v1/consommation/indicateurs}, liés aux paramètres de même nom (EF-04 : ET entre
 * filtres, OU entre les valeurs d'un filtre) ; un filtre absent ne restreint rien.
 */
public record FiltresIndicateursDemande(List<String> installation, List<String> unite, List<String> molecule,
                                        List<String> classeAtc, List<String> voie, List<String> regrouperPar, Integer page,
                                        Integer taille, List<String> medecin) {

    public FiltresIndicateursDemande {
        installation = valeurs(installation);
        unite = valeurs(unite);
        molecule = valeurs(molecule);
        classeAtc = valeurs(classeAtc);
        voie = valeurs(voie);
        regrouperPar = valeurs(regrouperPar);
        medecin = valeurs(medecin);
    }

    private static List<String> valeurs(List<String> valeurs) {
        return List.copyOf(Optional.ofNullable(valeurs).orElse(List.of()));
    }
}
