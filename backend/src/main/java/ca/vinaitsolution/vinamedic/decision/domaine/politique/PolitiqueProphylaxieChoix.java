package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.decision.domaine.service.DosesProphylaxie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Jugement;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.time.LocalDate;
import java.util.List;

/**
 * Choix de l'antibioprophylaxie (EF-28) : chaque dose d'induction est d'une molécule recommandée ({@code moleculesRecommandees}) ;
 * la première dose d'une autre molécule rend la chirurgie non conforme. Sans dose d'induction, le choix est sans objet (le moment
 * juge l'absence).
 */
public final class PolitiqueProphylaxieChoix extends PolitiqueProphylaxie {

    public static final String RECOMMANDEES = "moleculesRecommandees";
    public static final String MOTIF = "decision.motif.prophylaxie-choix";

    @Override
    public TypeCritere type() {
        return TypeCritere.PROPHYLAXIE_CHOIX;
    }

    @Override
    protected List<DefinitionParametre> parametresDuCritere() {
        return List.of(DefinitionParametre.molecules(RECOMMANDEES, true));
    }

    @Override
    protected Jugement jugerDoses(ActeChirurgical acte, DosesProphylaxie.Doses doses, Parametres parametres,
                                  LocalDate jour) {
        if (doses.induction().isEmpty()) {
            return Jugement.SANS_OBJET;
        }
        List<String> recommandees = parametres.codes(RECOMMANDEES);
        return doses.induction().stream().filter(prise -> !recommandees.contains(prise.molecule())).findFirst()
                .map(prise -> Jugement.nonConforme(motif(MOTIF, acte, molecule(prise)))).orElse(Jugement.CONFORME);
    }
}
