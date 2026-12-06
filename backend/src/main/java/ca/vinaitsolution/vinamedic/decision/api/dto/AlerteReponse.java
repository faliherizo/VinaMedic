package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/**
 * Alerte (EF-11) : usager (identifiant interne), règle, version de la règle, nature ({@code ALERTE} ou {@code AVERTISSEMENT}),
 * priorité (code et rang), état, « nouvelle du jour », report, motif (code stable et arguments, traduits par le client),
 * suggestion de la règle, instants d'émission et du dernier constat, version (ETag) ; lieu où l'usager séjourne aujourd'hui (VM-27),
 * absent s'il est inconnu ou hors de la portée d'installation de l'utilisateur.
 */
public record AlerteReponse(UUID id, UUID patientId, RegleAlerteReponse regle, int versionRegle, String strategie, String nature,
                            RangPrioriteReponse priorite, String etat, boolean estNouvelleDuJour, LocalDate reporteeAu,
                            MotifAlerteReponse motif, Map<String, String> suggestion, Instant emiseLe, Instant constateLe,
                            long version, LieuAlerteReponse lieu) {
}
