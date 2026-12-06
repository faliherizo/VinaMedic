package ca.vinaitsolution.vinamedic.identite.api.dto;

import java.time.LocalDate;
import java.util.List;

/** Filtres du journal des accès (VM-21) : natures (répétable), sujet exact, période de jours inclusifs, page. */
public record JournalAccesDemande(List<String> nature, String sujet, LocalDate debut, LocalDate fin, Integer page, Integer taille) {
}
