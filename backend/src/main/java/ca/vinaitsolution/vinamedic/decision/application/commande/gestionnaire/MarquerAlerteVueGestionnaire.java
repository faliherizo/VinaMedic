package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.commande.MarquerAlerteVueCommande;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;

/** L'alerte nouvelle passe à « vue » (EF-11), sur la version lue (ADR 0040). */
public class MarquerAlerteVueGestionnaire {

    private final AlerteRepository alertes;
    private final Horloge horloge;

    public MarquerAlerteVueGestionnaire(AlerteRepository alertes, Horloge horloge) {
        this.alertes = alertes;
        this.horloge = horloge;
    }

    public VersionAgregat traiter(MarquerAlerteVueCommande commande) {
        Alerte alerte = alertes.parId(commande.locataire(), commande.id()).orElseThrow(AlerteIntrouvable::new);
        alerte.marquerVue(new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        alertes.enregistrer(alerte);
        return alerte.revision().version();
    }
}
