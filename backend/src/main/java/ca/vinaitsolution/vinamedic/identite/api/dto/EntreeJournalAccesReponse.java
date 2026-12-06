package ca.vinaitsolution.vinamedic.identite.api.dto;

import java.time.Instant;

/** Entrée du journal des accès ; rang et empreintes nuls pour une entrée antérieure à la chaîne (VM-21). */
public record EntreeJournalAccesReponse(Long rang, Instant horodatage, String nature, String sujet, String methode, String origine,
                                        String detail, String precedente, String empreinte) {
}
