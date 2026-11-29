package ca.vinaitsolution.vinamedic.suivi.application.vue;

import java.util.UUID;

/** Personne à qui le suivi peut être confié : identifiant du compte et nom affiché, jamais son sujet. */
public record DestinataireVue(UUID id, String nom) {
}
