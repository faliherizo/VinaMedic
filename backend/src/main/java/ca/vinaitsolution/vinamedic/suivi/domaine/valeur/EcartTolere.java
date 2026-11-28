package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

/**
 * Nombre de jours sans administration qui ne rompent pas un antibiotique (VM-08, règle de continuité) : 1 par défaut, pour qu'une
 * dose aux 48 heures reste une seule période ; de {@value #MINIMUM} à {@value #MAXIMUM}.
 */
public record EcartTolere(int jours) {

    public static final int MINIMUM = 0;
    public static final int MAXIMUM = 3;

    public EcartTolere {
        if (jours < MINIMUM || jours > MAXIMUM) {
            throw new IllegalArgumentException("Écart toléré hors de [0, 3] jours");
        }
    }

    /** Jours à lire avant et après la fenêtre pour savoir si une période la déborde. */
    public int marge() {
        return jours + 1;
    }
}
