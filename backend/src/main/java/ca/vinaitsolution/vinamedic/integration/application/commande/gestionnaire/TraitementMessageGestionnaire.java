package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageAdministration;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageAdt;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageOrdonnance;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageOru;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessagePharmacieIncomplet;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;

/** Aiguille un message analysé vers le traitement de sa famille ; le type scellé rend l'aiguillage exhaustif. */
public class TraitementMessageGestionnaire {

    private final TraitementAdtGestionnaire adt;
    private final TraitementOruGestionnaire oru;
    private final TraitementPharmacieGestionnaire pharmacie;

    public TraitementMessageGestionnaire(TraitementAdtGestionnaire adt, TraitementOruGestionnaire oru,
                                         TraitementPharmacieGestionnaire pharmacie) {
        this.adt = adt;
        this.oru = oru;
        this.pharmacie = pharmacie;
    }

    public StatutMessage appliquer(Connecteur connecteur, MessageHl7 message) {
        return switch (message) {
            case MessageAdt admission -> adt.appliquer(connecteur, admission);
            case MessageOru resultat -> oru.appliquer(connecteur, resultat);
            case MessageAdministration administration -> pharmacie.appliquer(connecteur, administration);
            case MessageOrdonnance ordonnance -> pharmacie.appliquer(connecteur, ordonnance);
            case MessagePharmacieIncomplet incomplet -> pharmacie.appliquer(connecteur, incomplet);
        };
    }
}
