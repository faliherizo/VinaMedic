package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.decision.domaine.service.TraitementsEnCours;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Cible;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Passage de la voie parentérale à la voie orale : une molécule visée (celles que l'établissement sait relayer par voie orale)
 * administrée par {@code voieParenterale} sans interruption depuis au moins {@code joursMin} jours, jusqu'à hier ou aujourd'hui.
 */
public final class PolitiquePassageIvPo implements PolitiqueDepistage {

    public static final String VOIE = "voieParenterale";
    public static final String JOURS_MIN = "joursMin";
    public static final String MOTIF = "decision.motif.passage-iv-po";

    @Override
    public TypeCritere type() {
        return TypeCritere.PASSAGE_IV_PO;
    }

    @Override
    public List<DefinitionParametre> parametresPropres() {
        return List.of(DefinitionParametre.code(VOIE, true), DefinitionParametre.entier(JOURS_MIN, true, 1, 30));
    }

    @Override
    public Optional<Motif> evaluer(ContexteUsager contexte, Parametres parametres) {
        String voie = parametres.valeur(VOIE).orElseThrow();
        int joursMin = parametres.entier(JOURS_MIN);
        return TraitementsEnCours.plusLong(contexte.prisesVisees(Cible.de(parametres)).stream()
                        .filter(prise -> prise.voie().equals(voie)).toList(), contexte.jour())
                .filter(traitement -> traitement.jours() >= joursMin)
                .map(traitement -> new Motif(MOTIF, Map.of("molecule", traitement.molecule(), "voie", voie,
                        "jours", String.valueOf(traitement.jours()))));
    }
}
