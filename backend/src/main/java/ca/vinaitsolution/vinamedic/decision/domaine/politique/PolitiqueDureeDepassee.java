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
 * Durée de traitement dépassée : une molécule visée administrée sans interruption, jusqu'à hier ou aujourd'hui, depuis plus de
 * {@code dureeMaxJours} jours. Le motif nomme la molécule la plus longuement administrée, la durée et le seuil.
 */
public final class PolitiqueDureeDepassee implements PolitiqueDepistage {

    public static final String DUREE_MAX = "dureeMaxJours";
    public static final String MOTIF = "decision.motif.duree-depassee";

    @Override
    public TypeCritere type() {
        return TypeCritere.DUREE_DEPASSEE;
    }

    @Override
    public List<DefinitionParametre> parametresPropres() {
        return List.of(DefinitionParametre.entier(DUREE_MAX, true, 1, 90));
    }

    @Override
    public Optional<Motif> evaluer(ContexteUsager contexte, Parametres parametres) {
        int seuil = parametres.entier(DUREE_MAX);
        return TraitementsEnCours.plusLong(contexte.prisesVisees(Cible.de(parametres)), contexte.jour())
                .filter(traitement -> traitement.jours() > seuil)
                .map(traitement -> new Motif(MOTIF, Map.of("molecule", traitement.molecule(),
                        "jours", String.valueOf(traitement.jours()), "seuil", String.valueOf(seuil))));
    }
}
