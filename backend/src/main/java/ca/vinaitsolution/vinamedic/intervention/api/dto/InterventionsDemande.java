package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Filtres de la liste (EF-13, EF-04) : usager ; {@code type}, {@code resultat} (codes), {@code unite} (identifiant ; unité où l'usager
 * séjourne aujourd'hui), chacun répétable (OU entre ses valeurs, ET entre filtres, au plus 50 valeurs) ; période {@code du} / {@code au}
 * (AAAA-MM-JJ, bornes incluses) sur la date de l'intervention ; en attente seulement (sans résultat) ; page et taille.
 */
public record InterventionsDemande(Integer page, Integer taille, UUID patientId, List<String> type, List<String> resultat,
                                   Boolean enAttente, List<String> unite, String du, String au) {

    public InterventionsDemande {
        type = valeurs(type);
        resultat = valeurs(resultat);
        unite = valeurs(unite);
    }

    private static List<String> valeurs(List<String> valeurs) {
        return List.copyOf(Optional.ofNullable(valeurs).orElse(List.of()));
    }
}
