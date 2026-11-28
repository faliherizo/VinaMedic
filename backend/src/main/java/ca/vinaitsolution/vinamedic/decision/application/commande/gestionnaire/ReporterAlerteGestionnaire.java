package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.commande.ReporterAlerteCommande;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;

/** Reporte l'alerte ouverte à la date choisie (EF-11) : elle reviendra « nouvelle » ce jour-là (passage quotidien). */
public class ReporterAlerteGestionnaire {

    private final AlerteRepository alertes;
    private final Horloge horloge;

    public ReporterAlerteGestionnaire(AlerteRepository alertes, Horloge horloge) {
        this.alertes = alertes;
        this.horloge = horloge;
    }

    public VersionAgregat traiter(ReporterAlerteCommande commande) {
        Alerte alerte = alertes.parId(commande.locataire(), commande.id()).orElseThrow(AlerteIntrouvable::new);
        alerte.reporter(commande.jusquAu(), horloge.aujourdhui(),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        alertes.enregistrer(alerte);
        return alerte.revision().version();
    }
}
