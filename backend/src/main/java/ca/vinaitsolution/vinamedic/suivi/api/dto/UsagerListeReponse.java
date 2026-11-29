package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Usager d'une liste (EF-09, EF-17) : origine ({@code PORTEE|AJOUTE}), entrée (annotation, version ; absente tant qu'aucune
 * décision n'a été prise), séjour depuis l'ADT, alertes ouvertes, responsable du suivi. Ni nom ni identifiant de l'usager.
 */
public record UsagerListeReponse(UUID patientId, String origine, EntreeUsagerListeReponse entree, SejourUsagerListeReponse sejour,
                                 AlertesUsagerListeReponse alertes, SuiviUsagerListeReponse suivi) {

    /** Entrée de l'usager : version (If-Match), annotation, instant de la dernière modification. */
    public record EntreeUsagerListeReponse(long version, String annotation, Instant modifieeLe) {

        @Override
        public String toString() {
            return "EntreeUsagerListeReponse[version=" + version + ", annotation=***]";
        }
    }

    /** Lieu, durée en jours entiers, service, médecin, motif d'admission, sexe et âge à l'admission. */
    public record SejourUsagerListeReponse(UUID id, UUID installationId, UUID uniteId, LocalDateTime dansLUniteDepuis,
                                           LocalDateTime admisLe, LocalDateTime sortiLe, long dureeJours,
                                           OptionsListesTravailReponse.CodeListeTravailReponse specialite,
                                           MedecinListeTravailReponse medecin, OptionsListesTravailReponse.CodeListeTravailReponse motif,
                                           String sexe, Integer age) {
    }

    public record MedecinListeTravailReponse(String code, String nom) {
    }

    /** Alertes ouvertes : nombre, nouvelles du jour, priorité la plus haute (code, rang). */
    public record AlertesUsagerListeReponse(int ouvertes, int nouvellesDuJour, String prioriteCode, Integer prioriteRang) {
    }

    /** Responsable du suivi (nom affiché) et depuis quand. */
    public record SuiviUsagerListeReponse(String responsable, Instant depuis) {
    }
}
