package ca.vinaitsolution.vinamedic.decision.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.AnnulerChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.InscrireUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.SaisirChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.ActesChirurgicaux;
import ca.vinaitsolution.vinamedic.decision.application.port.ChirurgieLecture;
import ca.vinaitsolution.vinamedic.decision.application.port.ContexteClinique;
import ca.vinaitsolution.vinamedic.decision.application.port.TypesChirurgie;
import ca.vinaitsolution.vinamedic.decision.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireConformiteProphylaxieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerChirurgiesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerTypesChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.service.CalculConformiteProphylaxie;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesProphylaxie;
import ca.vinaitsolution.vinamedic.decision.domaine.port.ChirurgieRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.infrastructure.evenement.ProphylaxieEcouteur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.transaction.adaptateur.UniteDeTravailDecisionAdaptateur;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Câblage de l'antibioprophylaxie chirurgicale (VM-11) dans le module decision : seule cette classe choisit ses implémentations.
 * Les stratégies elles-mêmes s'enregistrent au registre du dépistage ({@code PolitiquesDepistage.livrees}).
 */
@Configuration
public class ConfigurationProphylaxie {

    /** Une seule source des stratégies : celles du registre du dépistage qui sont des stratégies d'antibioprophylaxie. */
    @Bean
    PolitiquesProphylaxie politiquesProphylaxie(PolitiquesDepistage depistage) {
        return PolitiquesProphylaxie.parmi(depistage);
    }

    @Bean
    UniteDeTravail uniteDeTravailDecision(PlatformTransactionManager transactions) {
        return new UniteDeTravailDecisionAdaptateur(new TransactionTemplate(transactions));
    }

    @Bean
    SaisirChirurgieGestionnaire.Lectures lecturesSaisieChirurgie(RepertoirePatients patients, TypesChirurgie types) {
        return new SaisirChirurgieGestionnaire.Lectures(patients, types);
    }

    @Bean
    SaisirChirurgieGestionnaire.Services servicesSaisieChirurgie(UniteDeTravail unite, PublicateurEvenements publicateur,
                                                                 GenerateurIdentifiant generateur, Horloge horloge) {
        return new SaisirChirurgieGestionnaire.Services(unite, publicateur, generateur, horloge);
    }

    @Bean
    SaisirChirurgieGestionnaire saisirChirurgieGestionnaire(ChirurgieRepository chirurgies,
                                                            SaisirChirurgieGestionnaire.Lectures lectures,
                                                            SaisirChirurgieGestionnaire.Services services) {
        return new SaisirChirurgieGestionnaire(chirurgies, lectures, services);
    }

    @Bean
    AnnulerChirurgieGestionnaire annulerChirurgieGestionnaire(ChirurgieRepository chirurgies, UniteDeTravail unite,
                                                              PublicateurEvenements publicateur, Horloge horloge) {
        return new AnnulerChirurgieGestionnaire(chirurgies, unite, publicateur, horloge);
    }

    @Bean
    ListerChirurgiesGestionnaire listerChirurgiesGestionnaire(ChirurgieLecture lecture, TypesChirurgie types,
                                                              AnnuaireAuteurs annuaire) {
        return new ListerChirurgiesGestionnaire(lecture, types, annuaire);
    }

    @Bean
    LireChirurgieGestionnaire lireChirurgieGestionnaire(ChirurgieLecture lecture, TypesChirurgie types, AnnuaireAuteurs annuaire) {
        return new LireChirurgieGestionnaire(lecture, types, annuaire);
    }

    @Bean
    ListerTypesChirurgieGestionnaire listerTypesChirurgieGestionnaire(TypesChirurgie types) {
        return new ListerTypesChirurgieGestionnaire(types);
    }

    @Bean
    CalculConformiteProphylaxie.Sources sourcesConformiteProphylaxie(ActesChirurgicaux actes, RegleRepository regles,
                                                                               ContexteClinique contexte,
                                                                               PolitiquesProphylaxie politiques) {
        return new CalculConformiteProphylaxie.Sources(actes, regles, contexte, politiques);
    }

    @Bean
    LireConformiteProphylaxieGestionnaire lireConformiteProphylaxieGestionnaire(CalculConformiteProphylaxie.Sources sources,
                                                                                Horloge horloge) {
        return new LireConformiteProphylaxieGestionnaire(sources, horloge);
    }

    /** Inscription au dépistage dans la transaction de la saisie ou de l'annulation d'un cas (ADR 0048). */
    @Bean
    ProphylaxieEcouteur prophylaxieEcouteur(InscrireUsagerGestionnaire inscription) {
        return new ProphylaxieEcouteur(inscription);
    }
}
