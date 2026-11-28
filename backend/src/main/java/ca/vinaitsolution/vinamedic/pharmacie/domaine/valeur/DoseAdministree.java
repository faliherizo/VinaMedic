package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import java.util.Objects;

/** Ce qui a été administré, déjà traduit dans le référentiel du tenant : molécule, quantité et unité, voie. */
public record DoseAdministree(AntimicrobienId antimicrobien, CodeAntimicrobien code, QuantiteAdministree quantite,
                              UniteDose unite, VoieAdministration voie) {

    public DoseAdministree {
        Objects.requireNonNull(antimicrobien, "antimicrobien");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(voie, "voie");
    }
}
