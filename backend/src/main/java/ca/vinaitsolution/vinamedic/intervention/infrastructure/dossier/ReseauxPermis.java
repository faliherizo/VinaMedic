package ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier;

import java.math.BigInteger;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Objects;

/**
 * Réseaux vers lesquels un dépôt peut partir (VM-13c, ADR 0060) : plages CIDR déclarées par l'exploitation (réseaux des établissements
 * joints par le tunnel). Aucune plage : aucun envoi (refus par défaut) — un tenant ne peut pas diriger la plateforme vers son
 * réseau privé, ses métadonnées ou un tiers (falsification de requêtes côté serveur).
 */
public final class ReseauxPermis {

    private final List<Plage> plages;

    private record Plage(byte[] reseau, int prefixe) {

        boolean contient(InetAddress adresse) {
            byte[] octets = adresse.getAddress();
            if (octets.length != reseau.length) {
                return false;
            }
            int decalage = octets.length * Byte.SIZE - prefixe;
            return new BigInteger(1, octets).shiftRight(decalage).equals(new BigInteger(1, reseau).shiftRight(decalage));
        }
    }

    private ReseauxPermis(List<Plage> plages) {
        this.plages = plages;
    }

    /** Plages en notation CIDR ({@code 10.20.0.0/16}, {@code fd12::/48}) ; une notation illisible arrête le démarrage. */
    public static ReseauxPermis de(List<String> notations) {
        return new ReseauxPermis(Objects.requireNonNull(notations, "notations").stream().map(String::strip)
                .filter(notation -> !notation.isEmpty()).map(ReseauxPermis::plage).toList());
    }

    public boolean contient(InetAddress adresse) {
        return plages.stream().anyMatch(plage -> plage.contient(adresse));
    }

    private static Plage plage(String notation) {
        String[] parties = notation.split("/", -1);
        if (parties.length != 2 || !parties[1].matches("[0-9]{1,3}") || !parties[0].matches("[0-9A-Fa-f.:]+")) {
            throw new IllegalArgumentException("Plage réseau illisible");
        }
        byte[] reseau = adresse(parties[0]);
        int prefixe = Integer.parseInt(parties[1]);
        if (prefixe > reseau.length * Byte.SIZE) {
            throw new IllegalArgumentException("Préfixe hors bornes");
        }
        return new Plage(reseau, prefixe);
    }

    /** Adresse littérale seulement (aucune résolution DNS : le motif ci-dessus n'admet que des chiffres, points et deux-points). */
    private static byte[] adresse(String litterale) {
        try {
            return InetAddress.getByName(litterale).getAddress();
        } catch (UnknownHostException illisible) {
            throw new IllegalArgumentException("Adresse illisible", illisible);
        }
    }
}
