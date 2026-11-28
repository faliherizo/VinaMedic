package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.decision.application.commande.InscrireUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;

/**
 * Inscription d'un usager au dépistage (S1, ADR 0048) : exécutée dans la transaction de la réception, sans autre connexion ;
 * l'évaluation suit à part. Un tenant dont le module {@code decision} est inactif n'inscrit rien.
 */
public class InscrireUsagerGestionnaire {

    private final BoiteDepistage boite;
    private final ModulesInactifs modules;
    private final Horloge horloge;

    public InscrireUsagerGestionnaire(BoiteDepistage boite, ModulesInactifs modules, Horloge horloge) {
        this.boite = boite;
        this.modules = modules;
        this.horloge = horloge;
    }

    public void traiter(InscrireUsagerCommande commande) {
        if (modules.modulesInactifs(commande.locataire()).contains(EvaluerUsagerGestionnaire.MODULE)) {
            return;
        }
        boite.inscrire(commande.locataire(), commande.patient(), commande.jourDonnee(), horloge.maintenant());
    }
}
