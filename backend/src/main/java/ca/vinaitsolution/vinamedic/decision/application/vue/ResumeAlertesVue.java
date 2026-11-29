package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.util.Objects;

/**
 * Résumé des alertes ouvertes d'un usager (VM-09) : nombre, nombre de nouvelles du jour, priorité la plus haute (plus petit rang) et
 * son code. Types neutres.
 */
public record ResumeAlertesVue(int ouvertes, int nouvellesDuJour, String prioriteCode, int prioriteRang) {

    public ResumeAlertesVue {
        Objects.requireNonNull(prioriteCode, "prioriteCode");
        if (ouvertes < 1 || nouvellesDuJour < 0 || nouvellesDuJour > ouvertes) {
            throw new IllegalArgumentException("résumé incohérent");
        }
    }
}
