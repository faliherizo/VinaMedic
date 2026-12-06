package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Administration telle que transmise par la source, en types neutres (VM-04) : usager et séjour déjà rapprochés, codes encore
 * ceux du système source. {@code action} : {@code AJOUT}, {@code REMPLACEMENT} ou {@code ANNULATION} ; {@code estAdministree}
 * faux pour une dose refusée ou non donnée (rien n'est enregistré, ou la correction annule).
 */
public record AdministrationRecueVue(String patientId, Optional<String> sejourId, Source source, String action,
                                     boolean estAdministree, Dose dose, LocalDateTime administreeLe,
                                     Optional<String> frequence, Optional<String> ordonnance,
                                     Optional<PrescripteurVue> prescripteur) {

    /**
     * Connecteur récepteur (code), son système source (clé des correspondances), identifiant de l'administration chez la source
     * (unique par connecteur) et identifiant de contrôle du message.
     */
    public record Source(String connecteur, String systeme, String identifiant, String controle) {
    }

    /** Codes de la source : médicament, unité, voie ; quantité administrée. */
    public record Dose(String codeMedicament, BigDecimal quantite, String codeUnite, String codeVoie) {
    }

    public AdministrationRecueVue {
        Objects.requireNonNull(sejourId, "sejourId");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(dose, "dose");
        Objects.requireNonNull(frequence, "frequence");
        Objects.requireNonNull(ordonnance, "ordonnance");
        Objects.requireNonNull(prescripteur, "prescripteur");
    }
}
