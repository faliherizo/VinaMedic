package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.decision.application.commande.ReevaluerCommande;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Passage quotidien d'un tenant (ADR 0048) : inscrit au dépistage, chacun en une seule écriture et sans limite, les usagers dont
 * une alerte reportée est échue (ils ne redeviennent « nouveaux » que si la règle se vérifie encore, EF-11) et les usagers suivis
 * dont la dernière donnée date d'hier ou d'aujourd'hui (règles temporelles, comme la durée dépassée). L'évaluation se fait ensuite
 * à la consommation de la boîte, chaque usager dans sa transaction. Idempotent : un usager déjà inscrit n'est pas dupliqué.
 */
public class ReevaluerGestionnaire {

    private final BoiteDepistage boite;
    private final ModulesInactifs modules;
    private final Horloge horloge;

    public ReevaluerGestionnaire(BoiteDepistage boite, ModulesInactifs modules, Horloge horloge) {
        this.boite = boite;
        this.modules = modules;
        this.horloge = horloge;
    }

    /** Rend le nombre d'inscriptions faites (un usager à la fois suivi et en report échu compte deux fois). */
    public int traiter(ReevaluerCommande commande) {
        if (modules.modulesInactifs(commande.locataire()).contains(EvaluerUsagerGestionnaire.MODULE)) {
            return 0;
        }
        LocalDate jour = horloge.aujourdhui();
        Instant maintenant = horloge.maintenant();
        return boite.inscrireReportsEchus(commande.locataire(), jour, maintenant)
                + boite.inscrireSuivis(commande.locataire(), jour.minusDays(1), maintenant);
    }
}
