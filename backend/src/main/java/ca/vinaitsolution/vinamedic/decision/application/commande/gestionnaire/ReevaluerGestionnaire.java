package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.decision.application.commande.EvaluerUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.ReevaluerCommande;
import ca.vinaitsolution.vinamedic.decision.application.port.SuiviUsagers;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.evenement.AlerteEmise;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Passage quotidien d'un tenant (ADR 0048) : les alertes reportées dont la date est atteinte redeviennent « nouvelles » (EF-11),
 * puis les usagers suivis dont la dernière donnée date d'hier ou d'aujourd'hui sont réévalués (règles temporelles, comme la
 * durée dépassée). Idempotent : un second passage le même jour ne crée rien.
 */
public class ReevaluerGestionnaire {

    public static final int REPORTS_MAXIMUM = 1000;

    private final AlerteRepository alertes;
    private final SuiviUsagers suivi;
    private final EvaluerUsagerGestionnaire evaluation;
    private final ModulesInactifs modules;
    private final PublicateurEvenements publicateur;
    private final Horloge horloge;

    /** Le passage s'appuie sur le dépistage d'un usager et sur les services qu'il emploie. */
    public ReevaluerGestionnaire(AlerteRepository alertes, EvaluerUsagerGestionnaire evaluation, SuiviUsagers suivi,
                                 EvaluerUsagerGestionnaire.Services services) {
        this.alertes = alertes;
        this.evaluation = evaluation;
        this.suivi = suivi;
        this.modules = services.modules();
        this.publicateur = services.publicateur();
        this.horloge = services.horloge();
    }

    public void traiter(ReevaluerCommande commande) {
        if (modules.modulesInactifs(commande.locataire()).contains(EvaluerUsagerGestionnaire.MODULE)) {
            return;
        }
        LocalDate jour = horloge.aujourdhui();
        Instant maintenant = horloge.maintenant();
        for (Alerte alerte : alertes.reportsEchus(commande.locataire(), jour, REPORTS_MAXIMUM)) {
            if (alerte.rearmerSiEchue(jour, maintenant)) {
                alertes.enregistrer(alerte);
                publicateur.publier(alerte.evenement(AlerteEmise.REARMEE, maintenant));
            }
        }
        suivi.aReevaluer(commande.locataire(), jour.minusDays(1), SuiviUsagers.REEVALUATIONS_MAXIMUM)
                .forEach(patient -> evaluation.traiter(new EvaluerUsagerCommande(commande.locataire(), patient, Optional.empty())));
    }
}
