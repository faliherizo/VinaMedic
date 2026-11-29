package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.TraiterAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.TraitementAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.infrastructure.publication.adaptateur.TraitementAlertesAdaptateur;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;

import java.util.function.Supplier;

/** Contrat de {@code TraitementAlertes} : adaptateur publié sur les doublures en mémoire du module decision. */
class TraitementAlertesMemoireTest implements TraitementAlertesContrat {

    private final ReglesMemoire regles = new ReglesMemoire();
    private final AlertesMemoire alertes = new AlertesMemoire(regles);
    private final PermissionsPersonneReglables personne = new PermissionsPersonneReglables();
    private final TraitementAlertes traitement = new TraitementAlertesAdaptateur(new TraiterAlerteGestionnaire(alertes,
            new HorlogeReglable(DecisionFabrique.MAINTENANT), personne));

    @Override
    public TraitementAlertes traitement() {
        return traitement;
    }

    @Override
    public void priverDeLaPermission() {
        personne.retirer();
    }

    @Override
    public RegleRepository regles() {
        return regles;
    }

    @Override
    public AlerteRepository alertes() {
        return alertes;
    }

    @Override
    public <T> T enTransaction(Supplier<T> traitement) {
        return traitement.get();
    }
}
