package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Doses en vigueur d'un jour, dans une unité : nombre et quantité totale. */
public record JourAdministreReponse(LocalDate jour, int nombre, BigDecimal quantiteTotale, String unite) {
}
