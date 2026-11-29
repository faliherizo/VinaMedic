package ca.vinaitsolution.vinamedic.suivi.application.vue;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Usager d'une liste de travail (EF-09, EF-17) composé à la lecture : origine, entrée (annotation, version), localisation et parcours
 * depuis l'ADT, résumé des alertes ouvertes, responsable du suivi. Ni nom ni identifiant de l'usager (identifiant interne seulement).
 */
public record UsagerListeVue(UUID patientId, String origine, Optional<EntreeVue> entree, Optional<SejourVue> sejour,
                             AlertesVue alertes, Optional<SuiviVue> suivi) {

    public UsagerListeVue {
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(origine, "origine");
        Objects.requireNonNull(entree, "entree");
        Objects.requireNonNull(sejour, "sejour");
        Objects.requireNonNull(alertes, "alertes");
        Objects.requireNonNull(suivi, "suivi");
    }

    public UsagerListeVue avecSuivi(Optional<SuiviVue> responsable) {
        return new UsagerListeVue(patientId, origine, entree, sejour, alertes, responsable);
    }

    /** Entrée de l'usager dans la liste ; l'annotation peut contenir un renseignement clinique (jamais journalisée). */
    public record EntreeVue(long version, Optional<String> annotation, Instant modifieeLe) {

        @Override
        public String toString() {
            return "EntreeVue[version=" + version + ", annotation=***]";
        }
    }

    /** Séjour (en cours, ou le dernier) : lieu, durée en jours entiers, service, médecin, motif, sexe et âge à l'admission. */
    public record SejourVue(UUID id, UUID installationId, Lieu lieu, Periode periode, Clinique clinique) {
    }

    public record Lieu(Optional<UUID> uniteId, Optional<LocalDateTime> depuis) {
    }

    public record Periode(LocalDateTime admisLe, Optional<LocalDateTime> sortiLe, long dureeJours) {
    }

    public record Clinique(Optional<CodeVue> specialite, Optional<MedecinVue> medecin, Optional<CodeVue> motif,
                           Optional<String> sexe, Optional<Integer> age) {
    }

    /** Code reçu de l'ADT et libellés du catalogue désigné (vides : non traduit). */
    public record CodeVue(String code, Map<String, String> libelles) {

        public CodeVue {
            libelles = Map.copyOf(libelles);
        }
    }

    public record MedecinVue(String code, String nom) {
    }

    /** Alertes ouvertes de l'usager : nombre, nouvelles du jour, priorité la plus haute (code, rang). */
    public record AlertesVue(int ouvertes, int nouvellesDuJour, Optional<String> prioriteCode, Optional<Integer> prioriteRang) {

        public static final AlertesVue AUCUNE = new AlertesVue(0, 0, Optional.empty(), Optional.empty());
    }

    /** Responsable du suivi (nom affiché ; vide si aucun compte ne porte plus ce sujet) et depuis quand. */
    public record SuiviVue(Optional<String> responsable, Instant depuis) {
    }
}
