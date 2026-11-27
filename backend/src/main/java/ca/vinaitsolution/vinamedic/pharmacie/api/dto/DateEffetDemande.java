package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.time.LocalDate;

/** Corps des changements de surveillance : la date à laquelle la molécule entre sous surveillance ou en sort. */
public record DateEffetDemande(LocalDate effetDu) {
}
