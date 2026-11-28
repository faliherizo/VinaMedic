package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.util.List;
import java.util.Optional;

/**
 * Stratégie de dépistage (EF-10) : elle déclare ses paramètres et, sur le contexte d'un usager et les valeurs d'une version de
 * règle déjà validées, rend le motif d'un constat ou rien. Aucune valeur fonctionnelle (seuil, molécule, fenêtre) n'y est écrite :
 * toutes viennent des paramètres (ADR 0005).
 */
public interface PolitiqueDepistage {

    TypeCritere type();

    /** Paramètres propres à la stratégie ; la cible commune (molécules, classes ATC) s'y ajoute. */
    List<DefinitionParametre> parametresPropres();

    /** Contrôles qui portent sur plusieurs paramètres à la fois (ex. au moins une dose) ; aucun par défaut. */
    default List<ErreurChamp> verifierEnsemble(Parametres parametres) {
        return List.of();
    }

    Optional<Motif> evaluer(ContexteUsager contexte, Parametres parametres);
}
