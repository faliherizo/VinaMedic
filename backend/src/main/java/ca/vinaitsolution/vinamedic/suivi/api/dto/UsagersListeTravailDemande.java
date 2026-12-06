package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.List;
import java.util.Objects;

/**
 * Page des usagers d'une liste : tri ({@code PRIORITE|AGE|SEXE|SPECIALITE|MOTIF|DUREE}, défaut PRIORITE), ordre ({@code asc|desc}),
 * en alerte seulement ; filtres à valeurs multiples (paramètre répété, au plus 50 valeurs de 20 caractères) par motif d'admission
 * (code reçu en PV2-3, VM-19), médecin traitant et spécialité (codes reçus de l'ADT, VM-26) ; page et taille. Pour l'export :
 * {@code format} ({@code xlsx}). Tous facultatifs.
 */
public record UsagersListeTravailDemande(Integer page, Integer taille, String tri, String ordre, Boolean enAlerte, String format,
                                         List<String> motif, List<String> medecin, List<String> specialite) {

    public UsagersListeTravailDemande {
        motif = List.copyOf(Objects.requireNonNullElse(motif, List.of()));
        medecin = List.copyOf(Objects.requireNonNullElse(medecin, List.of()));
        specialite = List.copyOf(Objects.requireNonNullElse(specialite, List.of()));
    }
}
