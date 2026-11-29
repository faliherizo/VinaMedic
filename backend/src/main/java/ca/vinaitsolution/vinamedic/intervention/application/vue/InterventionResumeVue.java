package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Intervention telle que listée : identité, état courant (type, résultat — vide : en attente —, recommandation), consignation,
 * dernier suivi, nombre d'entrées et version. Lue en base, l'auteur est un sujet et les valeurs n'ont que leur code ; habillée
 * pour la réponse, l'auteur est un nom affiché et les valeurs portent leurs libellés.
 */
public record InterventionResumeVue(UUID id, UUID patientId, Optional<UUID> alerteId, LocalDate du, Etat etat,
                                    Consignation consignation, Optional<LocalDate> dernierSuiviDu, int entrees, long version) {

    /** État courant, projection de l'historique. */
    public record Etat(ValeurInterventionVue type, Optional<ValeurInterventionVue> resultat, String recommandation) {

        public Etat {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(resultat, "resultat");
            Objects.requireNonNull(recommandation, "recommandation");
        }
    }

    /** Instant et auteur de la consignation. */
    public record Consignation(Instant le, AuteurVue par) {

        public Consignation {
            Objects.requireNonNull(le, "le");
            Objects.requireNonNull(par, "par");
        }
    }

    public InterventionResumeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(alerteId, "alerteId");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(consignation, "consignation");
        Objects.requireNonNull(dernierSuiviDu, "dernierSuiviDu");
    }

    public InterventionResumeVue habiller(Etat habille, AuteurVue auteur) {
        return new InterventionResumeVue(id, patientId, alerteId, du, habille, new Consignation(consignation.le(), auteur),
                dernierSuiviDu, entrees, version);
    }
}
