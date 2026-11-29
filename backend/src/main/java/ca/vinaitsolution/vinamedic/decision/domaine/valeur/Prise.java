package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Administration en vigueur d'un antimicrobien à l'usager (VM-04), vue du dépistage : code et classe ATC du référentiel, voie et
 * unité du tenant, jour, heure locale de l'administration (RXA-3, VM-04 ; jugée par l'antibioprophylaxie, VM-11) et quantité
 * administrée.
 */
public record Prise(String molecule, String codeAtc, String voie, LocalDateTime administreeLe, BigDecimal quantite, String unite) {

    public Prise {
        Objects.requireNonNull(molecule, "molecule");
        Objects.requireNonNull(codeAtc, "codeAtc");
        Objects.requireNonNull(voie, "voie");
        Objects.requireNonNull(administreeLe, "administreeLe");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(unite, "unite");
    }

    /** Jour de l'administration (au jour près, EF-25). */
    public LocalDate jour() {
        return administreeLe.toLocalDate();
    }
}
