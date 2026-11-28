package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.commande.DeclarerAlerteImpertinenteCommande;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;

/**
 * Close l'alerte comme impertinente, avec son motif (EF-11) : le même constat ne la recrée qu'après le délai de réarmement de la
 * règle.
 */
public class DeclarerAlerteImpertinenteGestionnaire {

    private final AlerteRepository alertes;
    private final Horloge horloge;

    public DeclarerAlerteImpertinenteGestionnaire(AlerteRepository alertes, Horloge horloge) {
        this.alertes = alertes;
        this.horloge = horloge;
    }

    public VersionAgregat traiter(DeclarerAlerteImpertinenteCommande commande) {
        Alerte alerte = alertes.parId(commande.locataire(), commande.id()).orElseThrow(AlerteIntrouvable::new);
        alerte.declarerImpertinente(commande.motif(), horloge.aujourdhui(),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        alertes.enregistrer(alerte);
        return alerte.revision().version();
    }
}
