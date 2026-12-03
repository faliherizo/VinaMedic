package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.intervention.application.commande.OperationDepotCommande;
import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.DepotNoteRepository;

/** Rejeu d'un dépôt en échec (VM-13c, R-4) : il repart en attente, ses tentatives remises à zéro ; 409 s'il n'est pas en échec. */
public class RejouerDepotGestionnaire {

    private final DepotNoteRepository depots;
    private final UniteDeTravail unite;

    public RejouerDepotGestionnaire(DepotNoteRepository depots, UniteDeTravail unite) {
        this.depots = depots;
        this.unite = unite;
    }

    /** Chargé sous verrou et mis à jour dans la même unité de travail : un envoi concurrent ne le reprend pas entre-temps. */
    public void traiter(OperationDepotCommande commande) {
        unite.executer(() -> {
            DepotNote depot = depots.charger(commande.locataire(), commande.depot());
            depot.rejouer();
            depots.mettreAJour(depot);
            return depot;
        });
    }
}
