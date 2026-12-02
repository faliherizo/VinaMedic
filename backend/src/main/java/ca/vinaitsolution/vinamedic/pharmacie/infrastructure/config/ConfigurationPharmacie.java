package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.AnnulerDddGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.AnnulerRetraitGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.CorrigerDddGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.CreerAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.DefinirDddGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.DesignerParametresPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.ModifierAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.PlacerSousSurveillanceGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.RetirerDeLaSurveillanceGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.RepriseLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.LireAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.LireParametresPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerAntimicrobiensGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerReprisesGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.validator.DoseDesigneeValidator;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage du module pharmacie : seule cette classe choisit les implémentations (inversion des dépendances). */
@Configuration
public class ConfigurationPharmacie {

    @Bean
    CreerAntimicrobienGestionnaire creerAntimicrobienGestionnaire(AntimicrobienRepository antimicrobiens,
                                                                  GenerateurIdentifiant generateur, Horloge horloge) {
        return new CreerAntimicrobienGestionnaire(antimicrobiens, generateur, horloge);
    }

    @Bean
    ModifierAntimicrobienGestionnaire modifierAntimicrobienGestionnaire(AntimicrobienRepository antimicrobiens,
                                                                        Horloge horloge) {
        return new ModifierAntimicrobienGestionnaire(antimicrobiens, horloge);
    }

    @Bean
    DoseDesigneeValidator doseDesigneeValidator(ParametresPharmacieRepository parametres, ValeursCatalogue catalogues) {
        return new DoseDesigneeValidator(parametres, catalogues);
    }

    @Bean
    DefinirDddGestionnaire definirDddGestionnaire(AntimicrobienRepository antimicrobiens, DoseDesigneeValidator doses,
                                                  Horloge horloge) {
        return new DefinirDddGestionnaire(antimicrobiens, doses, horloge);
    }

    @Bean
    PlacerSousSurveillanceGestionnaire placerSousSurveillanceGestionnaire(AntimicrobienRepository antimicrobiens, Horloge horloge) {
        return new PlacerSousSurveillanceGestionnaire(antimicrobiens, horloge);
    }

    @Bean
    RetirerDeLaSurveillanceGestionnaire retirerDeLaSurveillanceGestionnaire(AntimicrobienRepository antimicrobiens,
                                                                            Horloge horloge) {
        return new RetirerDeLaSurveillanceGestionnaire(antimicrobiens, horloge);
    }

    @Bean
    ListerAntimicrobiensGestionnaire listerAntimicrobiensGestionnaire(AntimicrobienLecture lecture, Horloge horloge) {
        return new ListerAntimicrobiensGestionnaire(lecture, horloge);
    }

    @Bean
    LireAntimicrobienGestionnaire lireAntimicrobienGestionnaire(AntimicrobienLecture lecture, Horloge horloge) {
        return new LireAntimicrobienGestionnaire(lecture, horloge);
    }

    @Bean
    LireParametresPharmacieGestionnaire lireParametresPharmacieGestionnaire(ParametresPharmacieRepository parametres,
                                                                            ValeursCatalogue catalogues,
                                                                            DesignationsCatalogues designations) {
        return new LireParametresPharmacieGestionnaire(parametres, catalogues, designations);
    }

    @Bean
    DesignerParametresPharmacieGestionnaire designerParametresPharmacieGestionnaire(ParametresPharmacieRepository parametres,
                                                                                    ValeursCatalogue catalogues,
                                                                                    Horloge horloge) {
        return new DesignerParametresPharmacieGestionnaire(parametres, catalogues, horloge);
    }

    @Bean
    AnnulerDddGestionnaire annulerDddGestionnaire(AntimicrobienRepository antimicrobiens, Horloge horloge) {
        return new AnnulerDddGestionnaire(antimicrobiens, horloge);
    }

    @Bean
    CorrigerDddGestionnaire corrigerDddGestionnaire(AntimicrobienRepository antimicrobiens, DoseDesigneeValidator doses,
                                                    Horloge horloge) {
        return new CorrigerDddGestionnaire(antimicrobiens, doses, horloge);
    }

    @Bean
    AnnulerRetraitGestionnaire annulerRetraitGestionnaire(AntimicrobienRepository antimicrobiens, Horloge horloge) {
        return new AnnulerRetraitGestionnaire(antimicrobiens, horloge);
    }

    @Bean
    ListerReprisesGestionnaire listerReprisesGestionnaire(RepriseLecture lecture, AnnuaireAuteurs annuaire) {
        return new ListerReprisesGestionnaire(lecture, annuaire);
    }
}
