package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Administrations en vigueur d'une molécule par une voie, un jour, dans une unité (VM-04, port {@code AdministrationsPatient}) :
 * nombre de doses et quantité totale.
 */
public record JourAdministre(Traitement traitement, LocalDate jour, int nombre, BigDecimal quantiteTotale, String unite) {

    public JourAdministre {
        Objects.requireNonNull(traitement, "traitement");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(quantiteTotale, "quantiteTotale");
        Objects.requireNonNull(unite, "unite");
    }

    /** Molécule (code du référentiel des antimicrobiens) et voie : une bande de la ligne du temps. */
    public record Traitement(String code, String voie) {

        public Traitement {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(voie, "voie");
        }
    }
}
