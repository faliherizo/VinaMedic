package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Moteur d'interface de l'établissement qui reçoit les dépôts HL7 (VM-13c, ADR 0060) : nom d'hôte ou adresse, port, TLS. Que l'hôte
 * soit dans les réseaux permis est vérifié à l'envoi (falsification de requêtes vers le réseau interne).
 */
public record DestinationMllp(String hote, int port, boolean estTls) {

    public static final String INVALIDE = "intervention.depot.destination-invalide";
    private static final Pattern HOTE = Pattern.compile("[A-Za-z0-9]([A-Za-z0-9.-]{0,251}[A-Za-z0-9])?");
    private static final int PORT_MAXIMAL = 65_535;

    public DestinationMllp {
        if (hote == null || !HOTE.matcher(hote).matches() || port < 1 || port > PORT_MAXIMAL) {
            throw ValidationEchouee.surLeChamp("destinationDepot", INVALIDE);
        }
    }
}
