package ca.vinaitsolution.vinamedic.identite.api.dto;

import java.util.UUID;

public record IdentiteExterneReponse(UUID id, String emetteur, String sujetExterne) {
}
