package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ImprimerNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.service.AssemblageNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteImprimee;

/**
 * Impression d'une note (EF-16, ADR 0054) : une écriture au journal de consultation, puis le PDF de la version courante. La
 * divulgation est consignée d'abord (événement synchrone : s'il échoue, rien n'est lu ni rendu).
 */
public class ImprimerNoteGestionnaire {

    private final EcrituresNotes notes;
    private final PublicateurEvenements publicateur;
    private final AssemblageNotePdf assemblage;

    public ImprimerNoteGestionnaire(EcrituresNotes notes, PublicateurEvenements publicateur, AssemblageNotePdf assemblage) {
        this.notes = notes;
        this.publicateur = publicateur;
        this.assemblage = assemblage;
    }

    public byte[] traiter(ImprimerNoteCommande commande) {
        LocataireId locataire = commande.locataire();
        NoteEvolutive note = notes.charger(locataire, commande.id());
        publicateur.publier(new NoteImprimee(locataire, commande.acteur(), note.identite().id().valeur(),
                note.identite().patient().valeur()));
        return assemblage.produire(locataire, note, note.courante().no(), commande.langue()).pdf();
    }
}
