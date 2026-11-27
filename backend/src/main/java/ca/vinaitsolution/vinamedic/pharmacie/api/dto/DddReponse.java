package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DddReponse(String voie, BigDecimal quantite, String unite, LocalDate effetDu) {
}
