package ca.vinaitsolution.vinamedic.rapport.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;

import java.util.List;

/**
 * Source d'un type de rapport (ADR 0055) : lit le calcul déjà livré par un module, par son port publié, et le rend en tableau. Les
 * critères reçus sont validés (filtres admis, regroupement proposé) ; une valeur de filtre mal formée lève une ValidationEchouee
 * nommant le filtre.
 */
public interface SourceRapport {

    TypeRapport type();

    /** Filtres admis (noms), dans l'ordre de présentation. */
    List<String> filtres();

    /** Regroupements proposés, le premier par défaut. */
    List<String> regroupements();

    TableauRapportVue produire(LocataireId locataire, Execution execution);

    /** Ce qu'une exécution demande : critères validés, période effective, langue des libellés. */
    record Execution(CriteresRapport criteres, PeriodeRapport periode, String langue) {
    }
}
