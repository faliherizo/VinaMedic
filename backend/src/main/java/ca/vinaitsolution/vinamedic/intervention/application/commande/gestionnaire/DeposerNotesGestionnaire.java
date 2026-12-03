package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DeposerNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.port.EnvoiDossierUsager;
import ca.vinaitsolution.vinamedic.intervention.application.service.AssemblageNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentDeposeVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteDeposee;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.DepotNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;

import java.util.Optional;

/**
 * Envoi des dépôts HL7 en attente d'un tenant (VM-13c, ADR 0060, R-3, R-4) : au plus {@value #LOT} par passage, les plus anciens
 * d'abord ; pour chacun, la divulgation est consignée, puis le PDF de la version signée est rendu et envoyé à la destination courante
 * du tenant ; l'accusé décide (déposé, ou nouvel essai jusqu'à l'échec). Sans destination (stratégie changée depuis), l'essai échoue.
 */
public class DeposerNotesGestionnaire {

    public static final int LOT = 20;
    public static final String DESTINATION_ABSENTE = "destination-absente";
    /** Le système qui dépose, nommé au journal de preuve (aucune personne n'agit au moment de l'envoi). */
    public static final Acteur DEPOSANT = new Acteur("vinamedic:depot-dossier");
    /** Les documents déposés au dossier sont rédigés dans la langue de référence (fr-CA). */
    static final String LANGUE = "fr-CA";

    /** Paramètres du tenant, envoi, assemblage du PDF, consignation. */
    public record Envoi(ParametresNotesRepository parametres, EnvoiDossierUsager envoi, AssemblageNotePdf assemblage,
                        PublicateurEvenements publicateur) {
    }

    private final DepotNoteRepository depots;
    private final EcrituresNotes notes;
    private final Envoi envoi;

    public DeposerNotesGestionnaire(DepotNoteRepository depots, EcrituresNotes notes, Envoi envoi) {
        this.depots = depots;
        this.notes = notes;
        this.envoi = envoi;
    }

    public void traiter(DeposerNotesCommande commande) {
        LocataireId locataire = commande.locataire();
        Optional<DestinationMllp> destination = envoi.parametres().lire(locataire).depot().destination();
        depots.aEnvoyer(locataire, LOT).forEach(depot -> {
            destination.ifPresentOrElse(cible -> envoyer(depot, cible), () -> depot.echouer(DESTINATION_ABSENTE, notes.maintenant()));
            depots.mettreAJour(depot);
        });
    }

    private void envoyer(DepotNote depot, DestinationMllp destination) {
        DepotNote.Identite identite = depot.identite();
        NoteEvolutive note = notes.charger(identite.locataire(), identite.note());
        envoi.publicateur().publier(new NoteDeposee(identite.locataire(), DEPOSANT, identite.note().valeur(),
                note.identite().patient().valeur()));
        AssemblageNotePdf.Produit produit = envoi.assemblage().produire(identite.locataire(), note, identite.versions().deposee(), LANGUE);
        EnvoiDossierUsager.Accuse accuse = envoi.envoi().envoyer(destination, new DocumentDeposeVue(identite.id().valeur(),
                identite.note().valeur(), new DocumentDeposeVue.Versions(identite.versions().deposee(), identite.versions().remplacee()),
                produit.document(), produit.pdf()));
        if (accuse.estAccepte()) {
            depot.deposer(accuse.controle().orElseThrow(), notes.maintenant());
        } else {
            depot.echouer(accuse.motif().orElseThrow(), notes.maintenant());
        }
    }
}
