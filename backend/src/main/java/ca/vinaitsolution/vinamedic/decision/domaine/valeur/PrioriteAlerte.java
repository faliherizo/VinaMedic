package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.util.Objects;

/**
 * Priorité d'une alerte : code de la valeur de l'échelle du tenant (catalogue désigné) et son rang (1 = la plus urgente), figé à
 * l'émission pour trier la liste côté serveur. Une valeur retirée de l'échelle garde son code et prend le rang {@value #HORS_ECHELLE}.
 */
public record PrioriteAlerte(String code, int rang) {

    public static final int HORS_ECHELLE = 9999;

    public PrioriteAlerte {
        Objects.requireNonNull(code, "code");
    }
}
