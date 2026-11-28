package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Fenêtres d'EF-26 autour de la date D de l'épisode : « avant » = [D − joursAvant ; D − 1], « pendant » = [D ; D + joursPendant
 * − 1], de 1 à {@value #JOURS_MAXIMUM} jours chacune, paramètres de la demande (aucune durée du logiciel).
 */
public record FenetreInfection(LocalDate episodeLe, int joursAvant, int joursPendant) {

    public static final int JOURS_MAXIMUM = 365;
    static final String EPISODE_REQUIS = "consommation.episode.requis";
    static final String JOURS_INVALIDES = "consommation.fenetre.jours-invalides";

    public FenetreInfection {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (episodeLe == null) {
            erreurs.add(new ErreurChamp("episodeLe", EPISODE_REQUIS));
        }
        if (joursAvant < 1 || joursAvant > JOURS_MAXIMUM) {
            erreurs.add(new ErreurChamp("joursAvant", JOURS_INVALIDES));
        }
        if (joursPendant < 1 || joursPendant > JOURS_MAXIMUM) {
            erreurs.add(new ErreurChamp("joursPendant", JOURS_INVALIDES));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }

    public Jours avant() {
        return new Jours(episodeLe.minusDays(joursAvant), episodeLe.minusDays(1));
    }

    public Jours pendant() {
        return new Jours(episodeLe, episodeLe.plusDays(joursPendant - 1L));
    }
}
