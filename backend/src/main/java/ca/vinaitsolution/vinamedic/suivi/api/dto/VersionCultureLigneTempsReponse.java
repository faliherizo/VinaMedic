package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Version reçue d'une culture ({@code PRELIMINAIRE}, {@code FINAL}, {@code CORRIGE}), datée du jour de sa réception. */
public record VersionCultureLigneTempsReponse(int numero, String statut, Instant recuLe, LocalDate jourReception,
                                              List<LibelleLigneTempsReponse> organismes) {
}
