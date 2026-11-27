package ca.vinaitsolution.vinamedic.integration.api.dto;

import java.util.UUID;

public record ConnecteurReponse(UUID id, String code, String nom, String systemeSource, UUID installationId, String typeDossier,
                                String typeProvincial, boolean actif) {
}
