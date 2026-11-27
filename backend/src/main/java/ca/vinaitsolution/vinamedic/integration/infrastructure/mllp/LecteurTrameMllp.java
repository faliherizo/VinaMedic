package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.function.LongSupplier;

/**
 * Trames MLLP d'une connexion (ST-15 règles 1 et 6) : {@code 0x0B} + message + {@code 0x1C 0x0D}. Les octets avant {@code 0x0B} sont ignorés ;
 * une trame peut arriver en plusieurs lectures TCP et plusieurs trames se suivre. Une trame est bornée en taille (chaque octet conservé
 * compte, {@code 0x1C} isolés compris) et en durée totale (un client qui distille ses octets n'occupe pas une place indéfiniment) ; au-delà,
 * la fin de trame n'est plus fiable et la connexion doit être fermée. Une fin de flux en cours de trame la perd.
 */
public final class LecteurTrameMllp {

    public static final int DEBUT = 0x0B;
    public static final int FIN = 0x1C;
    public static final int RETOUR = 0x0D;
    /** Début conservé d'une trame trop volumineuse : de quoi lire son en-tête pour l'accusé. */
    static final int DEBUT_CONSERVE = 1024;

    private final InputStream flux;
    private final Bornes bornes;

    /** Taille maximale d'une trame (octets), durée maximale (nanosecondes) et horloge monotone qui la mesure. */
    public record Bornes(long tailleMaximale, long dureeMaximaleNanos, LongSupplier horlogeNanos) {

        public static Bornes taille(long tailleMaximale) {
            return new Bornes(tailleMaximale, Long.MAX_VALUE, () -> 0L);
        }
    }

    public LecteurTrameMllp(InputStream flux, Bornes bornes) {
        this.flux = flux;
        this.bornes = bornes;
    }

    /** Résultat d'une lecture : une trame, une trame hors bornes (son début), ou la fin du flux. */
    public sealed interface Lecture permits Trame, TropVolumineuse, FinDeFlux {
    }

    public record Trame(byte[] octets) implements Lecture {
    }

    /** Trame au-delà de la taille ou de la durée maximale. */
    public record TropVolumineuse(byte[] debut) implements Lecture {
    }

    public record FinDeFlux() implements Lecture {
    }

    public Lecture lire() throws IOException {
        if (!chercherDebut()) {
            return new FinDeFlux();
        }
        long debut = bornes.horlogeNanos().getAsLong();
        ByteArrayOutputStream trame = new ByteArrayOutputStream();
        int octet = flux.read();
        while (octet >= 0) {
            int suivant = octet == FIN ? flux.read() : -2;
            if (suivant == RETOUR) {
                return new Trame(trame.toByteArray());
            }
            trame.write(octet);
            if (horsBornes(trame.size(), debut)) {
                return new TropVolumineuse(Arrays.copyOf(trame.toByteArray(), DEBUT_CONSERVE));
            }
            octet = suivant == -2 ? flux.read() : suivant;
        }
        return new FinDeFlux();
    }

    private boolean horsBornes(int taille, long debut) {
        return taille > bornes.tailleMaximale() || bornes.horlogeNanos().getAsLong() - debut > bornes.dureeMaximaleNanos();
    }

    private boolean chercherDebut() throws IOException {
        int octet = flux.read();
        while (octet >= 0 && octet != DEBUT) {
            octet = flux.read();
        }
        return octet == DEBUT;
    }
}
