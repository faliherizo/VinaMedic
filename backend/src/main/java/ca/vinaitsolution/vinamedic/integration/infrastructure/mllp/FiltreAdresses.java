package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import java.net.InetAddress;
import java.util.List;

/**
 * Adresses autorisées d'un écouteur (ST-15 règle 3) : blocs CIDR IPv4 ou IPv6 ({@code 10.0.0.0/8}, {@code fd00::/8}) ou adresses seules.
 * Liste vide : toute adresse (l'écouteur est alors protégé par TLS, règle 2). Les blocs sont analysés au démarrage : un bloc invalide
 * empêche le démarrage.
 */
public final class FiltreAdresses {

    private final List<Bloc> blocs;

    private FiltreAdresses(List<Bloc> blocs) {
        this.blocs = blocs;
    }

    public static FiltreAdresses de(List<String> notations) {
        return new FiltreAdresses(notations.stream().map(FiltreAdresses::bloc).toList());
    }

    public boolean admet(InetAddress adresse) {
        return blocs.isEmpty() || blocs.stream().anyMatch(bloc -> bloc.contient(adresse.getAddress()));
    }

    private static Bloc bloc(String notation) {
        String[] parties = notation.trim().split("/", 2);
        byte[] reseau = adresse(parties[0], notation);
        int longueur = parties.length == 1 ? reseau.length * Byte.SIZE : prefixe(parties[1], reseau.length * Byte.SIZE, notation);
        return new Bloc(reseau, longueur);
    }

    /** Adresse littérale seulement ({@link InetAddress#ofLiteral}) : aucun nom d'hôte n'est résolu (pas de dépendance au DNS). */
    private static byte[] adresse(String texte, String notation) {
        try {
            return InetAddress.ofLiteral(texte).getAddress();
        } catch (IllegalArgumentException erreur) {
            throw invalide(notation);
        }
    }

    private static int prefixe(String texte, int maximum, String notation) {
        if (!texte.matches("\\d{1,3}") || Integer.parseInt(texte) > maximum) {
            throw invalide(notation);
        }
        return Integer.parseInt(texte);
    }

    private static IllegalStateException invalide(String notation) {
        return new IllegalStateException("vinamedic.integration.mllp : adresse autorisée invalide « " + notation + " »");
    }

    /** Bloc CIDR : les {@code longueur} premiers bits de l'adresse doivent égaler ceux du réseau (même famille d'adresses). */
    record Bloc(byte[] reseau, int longueur) {

        boolean contient(byte[] adresse) {
            if (adresse.length != reseau.length) {
                return false;
            }
            int complets = longueur / Byte.SIZE;
            for (int rang = 0; rang < complets; rang++) {
                if (adresse[rang] != reseau[rang]) {
                    return false;
                }
            }
            int reste = longueur % Byte.SIZE;
            int masque = (0xFF << (Byte.SIZE - reste)) & 0xFF;
            return reste == 0 || (adresse[complets] & masque) == (reseau[complets] & masque);
        }
    }
}
