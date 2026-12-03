package ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Dépôt des notes au dossier de l'usager (VM-13c, ADR 0060) : réseaux permis des moteurs d'interface (aucun : aucun envoi), délais
 * de connexion et d'accusé, taille maximale du PDF, cadence de l'envoi et interrupteur de la planification.
 */
@ConfigurationProperties("vinamedic.notes.depots")
public record ProprietesDepotsNotes(List<String> reseauxPermis, Duration delaiConnexion, Duration delaiAccuse, int octetsMaximum,
                                    Duration intervalle) {

    public ProprietesDepotsNotes {
        reseauxPermis = Objects.requireNonNullElse(reseauxPermis, List.<String>of()).stream().filter(plage -> !plage.isBlank()).toList();
        delaiConnexion = Objects.requireNonNullElse(delaiConnexion, Duration.ofSeconds(5));
        delaiAccuse = Objects.requireNonNullElse(delaiAccuse, Duration.ofSeconds(15));
        octetsMaximum = octetsMaximum <= 0 ? 5 * 1024 * 1024 : octetsMaximum;
        intervalle = Objects.requireNonNullElse(intervalle, Duration.ofMinutes(1));
    }
}
