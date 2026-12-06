package ca.vinaitsolution.vinamedic.identite.domaine.service;

import ca.vinaitsolution.vinamedic.identite.domaine.entite.MaillonJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.TeteJournalAcces;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Vérification d'un tronçon du journal des accès (EF-34, VM-21) : rangs consécutifs depuis la tête donnée, chaque maillon lié au
 * précédent et d'empreinte recalculée identique. Rend le premier rang altéré.
 */
public final class ChaineJournalAcces {

    private ChaineJournalAcces() {
    }

    public static Optional<Long> premierRangAltere(TeteJournalAcces depart, List<MaillonJournalAcces> maillons,
                                                   UnaryOperator<String> empreinte) {
        TeteJournalAcces precedente = depart;
        for (MaillonJournalAcces maillon : maillons) {
            boolean estLie = maillon.rang() == precedente.rang() + 1 && maillon.precedente().equals(precedente.empreinte());
            if (!estLie || !maillon.estIntegre(empreinte)) {
                return Optional.of(precedente.rang() + 1);
            }
            precedente = maillon.commeTete();
        }
        return Optional.empty();
    }

    /**
     * Point de départ de la vérification : le plus ancien maillon conservé est rattaché à l'empreinte qu'il déclare, car la
     * rétention retire les maillons les plus anciens.
     */
    public static TeteJournalAcces depart(MaillonJournalAcces plusAncien) {
        return new TeteJournalAcces(plusAncien.rang() - 1, plusAncien.precedente());
    }

    /** La tête enregistrée doit être le dernier maillon vérifié : une tête en avance trahit des maillons retirés en fin de chaîne. */
    public static Optional<Long> rangManquantEnFin(TeteJournalAcces dernierVerifie, TeteJournalAcces tete) {
        return dernierVerifie.equals(tete) ? Optional.empty() : Optional.of(dernierVerifie.rang() + 1);
    }
}
