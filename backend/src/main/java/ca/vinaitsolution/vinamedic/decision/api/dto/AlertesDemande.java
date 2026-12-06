package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Filtres de la liste des alertes (EF-04, EF-11) : {@code etat} ({@code NOUVELLE|VUE|REPORTEE|TRAITEE|IMPERTINENTE}), {@code priorite}
 * (code de l'échelle), {@code regle} (code), {@code unite} (identifiant ; unité où l'usager séjourne aujourd'hui), chacun répétable
 * (OU entre ses valeurs, ET entre filtres, au plus 50 valeurs) ; nouvelles du jour seulement, usager ; page et taille. Tous facultatifs.
 */
public record AlertesDemande(Integer page, Integer taille, List<String> etat, List<String> priorite, Boolean nouvellesDuJour,
                             UUID patientId, List<String> regle, List<String> unite) {

    public AlertesDemande {
        etat = valeurs(etat);
        priorite = valeurs(priorite);
        regle = valeurs(regle);
        unite = valeurs(unite);
    }

    private static List<String> valeurs(List<String> valeurs) {
        return List.copyOf(Optional.ofNullable(valeurs).orElse(List.of()));
    }
}
