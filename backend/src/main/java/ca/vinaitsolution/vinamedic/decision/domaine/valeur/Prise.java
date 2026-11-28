package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Administration en vigueur d'un antimicrobien à l'usager (VM-04), vue du dépistage : code et classe ATC du référentiel, voie et
 * unité du tenant, jour et quantité administrée.
 */
public record Prise(String molecule, String codeAtc, String voie, LocalDate jour, BigDecimal quantite, String unite) {

    public Prise {
        Objects.requireNonNull(molecule, "molecule");
        Objects.requireNonNull(codeAtc, "codeAtc");
        Objects.requireNonNull(voie, "voie");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(unite, "unite");
    }
}
