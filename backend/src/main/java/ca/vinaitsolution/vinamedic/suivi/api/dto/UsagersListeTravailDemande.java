package ca.vinaitsolution.vinamedic.suivi.api.dto;

/**
 * Page des usagers d'une liste : tri ({@code PRIORITE|AGE|SEXE|SPECIALITE|MOTIF|DUREE}, défaut PRIORITE), ordre ({@code asc|desc}),
 * en alerte seulement, motif d'admission (code reçu en PV2-3, au plus 20 caractères, VM-19) ; page et taille. Pour l'export :
 * {@code format} ({@code xlsx}). Tous facultatifs.
 */
public record UsagersListeTravailDemande(Integer page, Integer taille, String tri, String ordre, Boolean enAlerte, String format,
                                         String motif) {
}
