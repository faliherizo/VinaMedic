package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Admission transmise par un autre module (identifiants en UUID textuels) : patient, installation, visite, unité, moment, et profil
 * démographique reçu (ST-20) — la naissance ne sert qu'à calculer l'âge à l'admission et n'est jamais conservée.
 */
public record AdmissionVue(String patientId, String installationId, String numeroVisite, String uniteId,
                           LocalDateTime moment, Profil profil) {

    public AdmissionVue {
        Objects.requireNonNull(profil, "profil");
    }

    /** Sexe (code du système source) et naissance transmis par le système d'admission (PID-8, PID-7). */
    public record Profil(String systemeSource, Optional<String> sexe, Optional<LocalDate> naissance) {

        public static final Profil INCONNU = new Profil("", Optional.empty(), Optional.empty());

        public Profil {
            Objects.requireNonNull(systemeSource, "systemeSource");
            Objects.requireNonNull(sexe, "sexe");
            Objects.requireNonNull(naissance, "naissance");
        }

        @Override
        public String toString() {
            return "Profil[***]";
        }
    }
}
