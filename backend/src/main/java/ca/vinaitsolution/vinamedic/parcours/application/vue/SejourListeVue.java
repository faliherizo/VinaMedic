package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Séjour de la liste d'une installation (ST-16 a, règle 6) : aucun nom ni identifiant du patient, seulement le lien vers sa fiche ;
 * durée en jours entiers (sortie, ou maintenant pour un séjour en cours, moins l'admission) ; contexte clinique sans diagnostic ; profil à
 * l'admission (sexe reçu, âge), jamais la naissance.
 */
public record SejourListeVue(UUID id, UUID patientId, String numeroVisite, LocalDateTime admisLe, Optional<LocalDateTime> sortiLe,
                             long dureeJours, CliniqueVue clinique, ProfilVue profil) {

    /** Profil à l'admission (ST-20, ADR 0032) : code de sexe reçu et âge en années révolues, chacun facultatif. */
    public record ProfilVue(Optional<String> sexe, Optional<Integer> age) {
    }

    public SejourListeVue avecClinique(CliniqueVue traduite) {
        return new SejourListeVue(id, patientId, numeroVisite, admisLe, sortiLe, dureeJours, traduite, profil);
    }
}
