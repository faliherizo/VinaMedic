package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Consommation d'un usager au jour près (EF-25) : jour × molécule × voie × unité, quantité totale et nombre de doses. */
public record ConsommationJourVue(LocalDate jour, String antimicrobienCode, String voie, String unite, BigDecimal quantiteTotale,
                                  int nombre) {
}
