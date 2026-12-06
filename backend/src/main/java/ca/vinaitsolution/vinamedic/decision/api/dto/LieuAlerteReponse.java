package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.UUID;

/**
 * Lieu où l'usager d'une alerte séjourne aujourd'hui (VM-27, EF-17) : installation (identifiant, code) et unité courante (identifiant,
 * nom ; {@code null} si aucun mouvement effectif ne la désigne). Absent de l'alerte si l'usager n'a pas de séjour en cours dans une
 * installation de la portée de l'utilisateur.
 */
public record LieuAlerteReponse(UUID installationId, String installationCode, UUID uniteId, String uniteNom) {
}
