package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import java.util.List;
import java.util.Objects;

/**
 * Groupe OBR tel que transmis par la source, en types neutres (VM-05) : résultat déjà remis au laboratoire (qui en connaît l'usager),
 * statut {@code PRELIMINAIRE}, {@code FINAL} ou {@code CORRIGE}, installation du connecteur, OBX encore en codes du système source.
 */
public record AntibiogrammesRecusVue(String systemeSource, String identifiantSource, String statut, String installationId,
                                     List<Observation> observations) {

    /** OBX : code (OBX-3.1), sous-identifiant (OBX-4), valeur (OBX-5), unité (OBX-6.1), interprétation (OBX-8), méthode (OBX-17.1). */
    public record Observation(String code, String sousIdentifiant, String valeur, String unite, String interpretation,
                              String methode) {
    }

    public AntibiogrammesRecusVue {
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(installationId, "installationId");
        observations = List.copyOf(observations);
    }
}
