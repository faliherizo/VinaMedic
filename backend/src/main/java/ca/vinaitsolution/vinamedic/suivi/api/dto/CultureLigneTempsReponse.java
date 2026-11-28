package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Culture : spécimen, prélèvement et son jour, versions reçues, isolats de l'antibiogramme (version courante). */
public record CultureLigneTempsReponse(UUID resultatId, LibelleLigneTempsReponse specimen, LocalDateTime preleveLe,
                                       LocalDate jourPrelevement, List<VersionCultureLigneTempsReponse> versions,
                                       List<IsolatLigneTempsReponse> isolats) {
}
