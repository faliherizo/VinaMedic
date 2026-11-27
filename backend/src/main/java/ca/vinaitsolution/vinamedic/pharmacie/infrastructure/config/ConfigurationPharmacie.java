package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.CreerAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.DefinirDddGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.ModifierAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.PlacerSousSurveillanceGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.RetirerDeLaSurveillanceGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerAntimicrobiensGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage du module pharmacie : seule cette classe choisit les implémentations (inversion des dépendances). */
@Configuration
public class ConfigurationPharmacie {

    @Bean
    CreerAntimicrobienGestionnaire creerAntimicrobienGestionnaire(AntimicrobienRepository antimicrobiens,
                                                                  GenerateurIdentifiant generateur) {
        return new CreerAntimicrobienGestionnaire(antimicrobiens, generateur);
    }

    @Bean
    ModifierAntimicrobienGestionnaire modifierAntimicrobienGestionnaire(AntimicrobienRepository antimicrobiens) {
        return new ModifierAntimicrobienGestionnaire(antimicrobiens);
    }

    @Bean
    DefinirDddGestionnaire definirDddGestionnaire(AntimicrobienRepository antimicrobiens) {
        return new DefinirDddGestionnaire(antimicrobiens);
    }

    @Bean
    PlacerSousSurveillanceGestionnaire placerSousSurveillanceGestionnaire(AntimicrobienRepository antimicrobiens) {
        return new PlacerSousSurveillanceGestionnaire(antimicrobiens);
    }

    @Bean
    RetirerDeLaSurveillanceGestionnaire retirerDeLaSurveillanceGestionnaire(AntimicrobienRepository antimicrobiens) {
        return new RetirerDeLaSurveillanceGestionnaire(antimicrobiens);
    }

    @Bean
    ListerAntimicrobiensGestionnaire listerAntimicrobiensGestionnaire(AntimicrobienLecture lecture, Horloge horloge) {
        return new ListerAntimicrobiensGestionnaire(lecture, horloge);
    }
}
