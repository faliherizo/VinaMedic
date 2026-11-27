package ca.vinaitsolution.vinamedic.integration.application.vue;

import java.util.Optional;

/**
 * Accusé d'un message reçu par un transport sans jeton (ST-15) : code (AA, AE, AR), motif stable, MSH-10 reçu (vide s'il est illisible)
 * et texte de l'accusé. Aucun renseignement de patient : l'accusé ne reprend que l'en-tête neutralisé et des codes.
 */
public record AccuseVue(String code, Optional<String> motif, String controleRecu, String contenu) {
}
