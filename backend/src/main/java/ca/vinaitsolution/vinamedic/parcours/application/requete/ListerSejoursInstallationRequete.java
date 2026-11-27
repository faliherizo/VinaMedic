package ca.vinaitsolution.vinamedic.parcours.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresSejours;

import java.util.UUID;

/** Séjours d'une installation (ST-16 a, règle 6) : période, filtres, tri et page tels que saisis, validés par le gestionnaire. */
public record ListerSejoursInstallationRequete(LocataireId locataire, UUID installation, CriteresSejours.Periode periode,
                                               CriteresSejours.Filtres filtres, Affichage affichage) {

    /** Tri et page demandés. */
    public record Affichage(CriteresSejours.Tri tri, Pagination pagination) {
    }
}
