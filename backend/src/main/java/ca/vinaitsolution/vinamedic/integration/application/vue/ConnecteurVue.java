package ca.vinaitsolution.vinamedic.integration.application.vue;

import java.util.Optional;
import java.util.UUID;

public record ConnecteurVue(UUID id, String code, String nom, String systemeSource, UUID installationId, String typeDossier,
                            Optional<String> typeProvincial, boolean estActif) {
}
