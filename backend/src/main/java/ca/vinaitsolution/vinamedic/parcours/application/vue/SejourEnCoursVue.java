package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Séjour publié aux listes de travail (VM-09, EF-17) : usager, installation, unité courante et depuis quand (vides après la sortie),
 * admission, sortie effective, médecin traitant, spécialité et motif d'admission (traduits s'il existe une correspondance), sexe et
 * âge à l'admission. Jamais de diagnostic ni d'identifiant de l'usager.
 */
public record SejourEnCoursVue(UUID id, UUID patientId, UUID installationId, Localisation localisation, Periode periode,
                               Clinique clinique) {

    public SejourEnCoursVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(installationId, "installationId");
        Objects.requireNonNull(localisation, "localisation");
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(clinique, "clinique");
    }

    /** Unité du dernier mouvement effectif et début de ce mouvement ; vides après la sortie. */
    public record Localisation(Optional<UUID> uniteId, Optional<LocalDateTime> depuis) {

        public static final Localisation AUCUNE = new Localisation(Optional.empty(), Optional.empty());
    }

    public record Periode(LocalDateTime admisLe, Optional<LocalDateTime> sortiLe) {

        public Periode {
            Objects.requireNonNull(admisLe, "admisLe");
            Objects.requireNonNull(sortiLe, "sortiLe");
        }
    }

    /** Contexte clinique sans diagnostic : médecin, spécialité, motif d'admission, profil à l'admission. */
    public record Clinique(Optional<CliniqueVue.MedecinVue> medecin, Optional<CliniqueVue.CodeVue> specialite,
                           Optional<CliniqueVue.CodeVue> motif, SejourListeVue.ProfilVue profil) {

        public static final Clinique VIDE = new Clinique(Optional.empty(), Optional.empty(), Optional.empty(),
                new SejourListeVue.ProfilVue(Optional.empty(), Optional.empty()));
    }
}
