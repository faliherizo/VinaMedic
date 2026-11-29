package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.decision.application.commande.TraiterAlerteCommande;
import ca.vinaitsolution.vinamedic.decision.application.port.PermissionsPersonne;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.TraitementAlerteInterdit;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;

/**
 * Close l'alerte comme traitée par une intervention (VM-12, EF-11). Appelé depuis un autre module, hors des routes du module :
 * la permission de traiter les alertes est donc vérifiée ici, avant toute lecture (refus par défaut, 403). Une alerte d'un autre
 * usager est tenue pour introuvable, comme celle d'un autre tenant ; le même constat ne la recrée qu'après le délai de réarmement
 * de la règle.
 */
public class TraiterAlerteGestionnaire {

    private final AlerteRepository alertes;
    private final Horloge horloge;
    private final PermissionsPersonne personne;

    public TraiterAlerteGestionnaire(AlerteRepository alertes, Horloge horloge, PermissionsPersonne personne) {
        this.alertes = alertes;
        this.horloge = horloge;
        this.personne = personne;
    }

    public void traiter(TraiterAlerteCommande commande) {
        if (!personne.permissions().contains(PermissionsPersonne.TRAITER_ALERTES)) {
            throw new TraitementAlerteInterdit();
        }
        Alerte alerte = alertes.parId(commande.locataire(), commande.alerte())
                .filter(trouvee -> trouvee.identite().cle().patient().equals(commande.patient()))
                .orElseThrow(AlerteIntrouvable::new);
        alerte.traiter(horloge.aujourdhui(), commande.modification());
        alertes.enregistrer(alerte);
    }
}
