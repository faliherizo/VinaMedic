package ca.vinaitsolution.vinamedic.audit.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.audit.application.commande.JournaliserModificationCommande;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.JournaliserModificationGestionnaire;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.DomaineConfiguration;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.suivi.domaine.evenement.SuiviTransfere;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Journalise chaque prise en charge et chaque transfert du suivi d'un usager (VM-09, EF-17 « transfert journalisé ») au journal
 * chaîné, de façon synchrone et dans la transaction de l'écriture (ADR 0013, comme le rejeu d'un message) : une erreur ici annule le
 * transfert. Seuls les sujets de l'ancien et du nouveau responsable sont journalisés, jamais une donnée clinique.
 */
@Component
public class SuiviTransfereEcouteur {

    static final String DOMAINE = "suivi.suivi.transferer";

    private final JournaliserModificationGestionnaire journal;

    public SuiviTransfereEcouteur(JournaliserModificationGestionnaire journal) {
        this.journal = journal;
    }

    @EventListener
    public void journaliser(SuiviTransfere evenement) {
        SortedMap<String, String> contenu = new TreeMap<>();
        evenement.de().map(Acteur::sujet).ifPresent(de -> contenu.put("de", de));
        contenu.put("vers", evenement.vers().sujet());
        journal.traiter(new JournaliserModificationCommande(evenement.locataire(), new Modification(evenement.auteur().sujet(),
                new DomaineConfiguration(DOMAINE), evenement.patient().toString(), contenu)));
    }
}
