package ca.vinaitsolution.vinamedic.consommation.domaine.service;

import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Lieu;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.PeriodeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Presence;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Jours-présence par unité au recensement de fin de journée : un jour d est compté à l'unité où se trouve l'usager à la fin du
 * jour d, soit pour chaque présence les jours début::date à fin::date − 1 (en cours : jusqu'à la fin de la période). Le jour
 * d'admission est compté, celui de la sortie ne l'est pas (convention de {@code parcours}, ST-03 bis).
 */
public final class RecensementJours {

    private RecensementJours() {
    }

    public static Map<Lieu, Long> jours(List<Presence> presences, PeriodeConsommation periode) {
        Map<Lieu, Long> jours = new HashMap<>();
        for (Presence presence : presences) {
            long compte = joursDans(presence, periode);
            if (compte > 0) {
                jours.merge(presence.lieu(), compte, Long::sum);
            }
        }
        return Map.copyOf(jours);
    }

    private static long joursDans(Presence presence, PeriodeConsommation periode) {
        LocalDate premier = max(presence.debut().toLocalDate(), periode.du());
        LocalDate dernier = presence.fin().map(fin -> fin.toLocalDate().minusDays(1))
                .filter(jour -> jour.isBefore(periode.au())).orElse(periode.au());
        return Math.max(0, ChronoUnit.DAYS.between(premier, dernier) + 1);
    }

    private static LocalDate max(LocalDate une, LocalDate autre) {
        return une.isAfter(autre) ? une : autre;
    }
}
