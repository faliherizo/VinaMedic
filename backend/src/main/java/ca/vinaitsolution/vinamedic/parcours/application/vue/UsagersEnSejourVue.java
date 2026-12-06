package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.util.Set;
import java.util.UUID;

/**
 * Usagers en séjour dans un ensemble d'unités (VM-26) : identifiants seuls, sans contexte clinique ; {@code depasse} : la limite
 * demandée est dépassée, l'ensemble est incomplet et l'appelant refuse sa lecture.
 */
public record UsagersEnSejourVue(Set<UUID> patients, boolean depasse) {

    public static final UsagersEnSejourVue AUCUN = new UsagersEnSejourVue(Set.of(), false);

    public UsagersEnSejourVue {
        patients = Set.copyOf(patients);
    }
}
