package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

/**
 * Fuseau où s'évalue le jour civil d'un instant (VM-08, « au jour près ») : celui de la plateforme ({@code America/Toronto}) tant
 * que le fuseau propre au tenant n'est pas lu par la ligne du temps. Un horodatage local reçu en HL7 garde sa propre date.
 */
public record FuseauPlateforme(ZoneId zone) {

    public FuseauPlateforme {
        Objects.requireNonNull(zone, "zone");
    }

    public LocalDate jourDe(Instant instant) {
        return LocalDate.ofInstant(instant, zone);
    }

    /** Premier instant du jour civil (minuit dans le fuseau, ou la première heure qui existe un jour de changement d'heure). */
    public Instant debutDu(LocalDate jour) {
        return jour.atStartOfDay(zone).toInstant();
    }
}
