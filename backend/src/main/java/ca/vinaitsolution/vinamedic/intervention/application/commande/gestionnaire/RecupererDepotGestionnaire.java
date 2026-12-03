package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.intervention.application.commande.OperationDepotCommande;
import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.intervention.application.service.AssemblageNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteDeposee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.DepotNonRecuperable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.DepotNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;

import java.time.Instant;

/**
 * Récupération par le système de l'établissement (VM-13c, ADR 0060, R-3, R-5) : le PDF de la version déposée, la divulgation
 * consignée d'abord au nom du compte qui récupère ; puis l'accusé, qui marque le dépôt déposé. Un dépôt qui ne se récupère pas
 * (stratégie HL7) : 409.
 */
public class RecupererDepotGestionnaire {

    /** Consignation, assemblage du PDF, unité de travail de l'accusé. */
    public record Edition(PublicateurEvenements publicateur, AssemblageNotePdf assemblage, UniteDeTravail unite) {
    }

    private final DepotNoteRepository depots;
    private final EcrituresNotes notes;
    private final Edition edition;

    public RecupererDepotGestionnaire(DepotNoteRepository depots, EcrituresNotes notes, Edition edition) {
        this.depots = depots;
        this.notes = notes;
        this.edition = edition;
    }

    /** PDF de la version déposée. */
    public byte[] document(OperationDepotCommande commande) {
        DepotNote depot = recuperable(commande);
        NoteEvolutive note = notes.charger(commande.locataire(), depot.identite().note());
        edition.publicateur().publier(new NoteDeposee(commande.locataire(), commande.acteur(), depot.identite().note().valeur(),
                note.identite().patient().valeur()));
        return edition.assemblage().produire(commande.locataire(), note, depot.identite().versions().deposee(),
                DeposerNotesGestionnaire.LANGUE).pdf();
    }

    /** Accusé de récupération : le dépôt est déposé ; 409 s'il l'était déjà. */
    public void accuser(OperationDepotCommande commande) {
        edition.unite().executer(() -> {
            DepotNote depot = recuperable(commande);
            Instant maintenant = notes.maintenant();
            depot.accuser(maintenant);
            depots.mettreAJour(depot);
            return depot;
        });
    }

    private DepotNote recuperable(OperationDepotCommande commande) {
        DepotNote depot = depots.charger(commande.locataire(), commande.depot());
        if (depot.identite().strategie() != StrategieDepotDossier.RECUPERATION) {
            throw new DepotNonRecuperable();
        }
        return depot;
    }
}
