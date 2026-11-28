package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Groupe OBR tel que transmis par la source, en types neutres (VM-05) : résultat déjà remis au laboratoire (qui en connaît l'usager),
 * statut {@code PRELIMINAIRE}, {@code FINAL} ou {@code CORRIGE} du groupe, installation du connecteur, OBX encore en codes du
 * système source ; pour un OBR enfant, la référence de son parent (OBR-29, OBR-26).
 */
public record AntibiogrammesRecusVue(String systemeSource, String identifiantSource, String statut, String installationId,
                                     List<Observation> observations, Optional<Parent> parent) {

    /** OBX : code (OBX-3.1), sous-identifiant (OBX-4), valeur (OBX-5), unité (OBX-6.1), interprétation (OBX-8), méthode (OBX-17.1). */
    public record Observation(String code, String sousIdentifiant, String valeur, String unite, String interpretation,
                              String methode) {
    }

    /** Résultat parent d'un OBR enfant (OBR-29), numéro de l'isolat (OBR-26.2) et code source de son organisme (OBR-26.3). */
    public record Parent(String identifiantSource, String isolat, String codeOrganisme) {
    }

    public AntibiogrammesRecusVue {
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(installationId, "installationId");
        Objects.requireNonNull(parent, "parent");
        observations = List.copyOf(observations);
    }
}
