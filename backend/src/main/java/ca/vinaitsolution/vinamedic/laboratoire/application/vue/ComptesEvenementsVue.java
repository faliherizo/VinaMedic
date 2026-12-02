package ca.vinaitsolution.vinamedic.laboratoire.application.vue;

import java.util.List;

/**
 * Événements comptés par analyse (VM-16b), en types neutres ; {@code depasse} : une borne de lecture est atteinte, les comptes sont
 * vides et l'appelant refuse son calcul.
 */
public record ComptesEvenementsVue(List<Compte> comptes, boolean depasse) {

    public static final ComptesEvenementsVue DEPASSE = new ComptesEvenementsVue(List.of(), true);

    public ComptesEvenementsVue {
        comptes = List.copyOf(comptes);
    }

    /** Analyse d'événement (UUID textuel) et nombre d'usagers ayant un premier événement dans la période. */
    public record Compte(String analyse, int evenements) {
    }

    /** Total des événements, toutes analyses confondues. */
    public long total() {
        return comptes.stream().mapToLong(Compte::evenements).sum();
    }
}
