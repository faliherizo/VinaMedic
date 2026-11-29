package ca.vinaitsolution.vinamedic.decision.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.TraiterAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.PermissionsPersonne;
import ca.vinaitsolution.vinamedic.decision.application.port.TraitementAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.infrastructure.publication.adaptateur.TraitementAlertesAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.session.adaptateur.PermissionsPersonneAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Câblage du port publié {@code TraitementAlertes} (VM-12, ADR 0051), à part de {@code ConfigurationDecision} : l'alerte traitée
 * par une intervention s'ajoute au module sans en réorganiser le câblage.
 */
@Configuration
public class ConfigurationTraitementAlertes {

    @Bean
    PermissionsPersonne permissionsPersonneDecision() {
        return new PermissionsPersonneAdaptateur();
    }

    @Bean
    TraiterAlerteGestionnaire traiterAlerteGestionnaire(AlerteRepository alertes, Horloge horloge, PermissionsPersonne personne) {
        return new TraiterAlerteGestionnaire(alertes, horloge, personne);
    }

    @Bean
    TraitementAlertes traitementAlertes(TraiterAlerteGestionnaire traitement) {
        return new TraitementAlertesAdaptateur(traitement);
    }
}
