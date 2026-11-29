package ca.vinaitsolution.vinamedic.audit.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.audit.application.commande.ConsignerConsultationCommande;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.ConsignerConsultationGestionnaire;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.NatureConsultation;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.InterventionJournalisee;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Consigne au journal de preuve chaque entrée ajoutée à l'historique d'une intervention (VM-12, EF-34, ADR 0051), de façon
 * synchrone, dans la transaction de l'écriture : un échec ici annule l'écriture. Aucun texte clinique (ni recommandation, ni
 * commentaire, ni motif) : la nature de l'entrée, l'usager et l'intervention seulement.
 */
@Component
public class InterventionJournaliseeEcouteur {

    private static final Map<String, NatureConsultation> NATURES = Map.of("CONSIGNATION", NatureConsultation.INTERVENTION_CONSIGNEE,
            "SUIVI", NatureConsultation.INTERVENTION_SUIVIE, "CORRECTION", NatureConsultation.INTERVENTION_CORRIGEE);

    private final ConsignerConsultationGestionnaire consignation;

    public InterventionJournaliseeEcouteur(ConsignerConsultationGestionnaire consignation) {
        this.consignation = consignation;
    }

    @EventListener
    public void consigner(InterventionJournalisee evenement) {
        NatureConsultation nature = Optional.ofNullable(NATURES.get(evenement.nature()))
                .orElseThrow(() -> new IllegalArgumentException("Nature d'entrée inconnue"));
        consignation.traiter(new ConsignerConsultationCommande(evenement.locataire(), evenement.acteur(),
                new ConsignerConsultationCommande.Objet(nature, evenement.patient(), evenement.intervention()), Optional.empty()));
    }
}
