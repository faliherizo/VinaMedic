package ca.vinaitsolution.vinamedic.parcours.api.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/** Séjour de la liste d'une installation (ST-16 a) : lien vers la fiche par {@code patientId}, aucun nom ni identifiant du patient. */
public record SejourListeReponse(UUID id, UUID patientId, String numeroVisite, LocalDateTime admisLe, LocalDateTime sortiLe, long dureeJours,
                                 SejourReponse.CliniqueReponse clinique, ProfilReponse profil) {

    /** Profil à l'admission (ST-20) : code de sexe reçu et âge en années révolues ; absents s'ils n'ont pas été transmis. */
    public record ProfilReponse(String sexe, Integer age) {
    }
}
