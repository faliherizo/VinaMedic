package ca.vinaitsolution.vinamedic.intervention.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirDepotNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DeposerNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.RecupererDepotGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.RejouerDepotGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.port.DepotNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.EnvoiDossierUsager;
import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerDepotsGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.service.AssemblageNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.service.DepotsNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.DepotNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier.adaptateur.EnvoiMdmMllpAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesDepotsNotes;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Dépôt des notes au dossier de l'usager (VM-13c, ADR 0060) : stratégies, envoi HL7 par MLLP, récupération, rejeu. */
@Configuration
public class ConfigurationDepotsNotes {

    @Bean
    EnvoiDossierUsager envoiDossierUsager(ProprietesDepotsNotes proprietes, Horloge horloge, Clock horlogeSysteme) {
        return EnvoiMdmMllpAdaptateur.parDefaut(proprietes, horloge, horlogeSysteme.getZone());
    }

    @Bean
    DepotsNotes depotsDossierNotes(EcrituresNotes ecritures, ParametresNotesRepository parametres, DepotNoteRepository depots,
                                   DepotsNotes.Services services) {
        return new DepotsNotes(ecritures, parametres, depots, services);
    }

    @Bean
    DepotsNotes.Services servicesDepotsNotes(GenerateurIdentifiant generateur, UniteDeTravail unite) {
        return new DepotsNotes.Services(generateur, unite);
    }

    @Bean
    DeposerNotesGestionnaire.Envoi envoiDepotsNotes(ParametresNotesRepository parametres, EnvoiDossierUsager envoi,
                                                    AssemblageNotePdf assemblage, PublicateurEvenements publicateur) {
        return new DeposerNotesGestionnaire.Envoi(parametres, envoi, assemblage, publicateur);
    }

    @Bean
    DeposerNotesGestionnaire deposerNotesGestionnaire(DepotNoteRepository depots, EcrituresNotes ecritures,
                                                      DeposerNotesGestionnaire.Envoi envoi) {
        return new DeposerNotesGestionnaire(depots, ecritures, envoi);
    }

    @Bean
    RejouerDepotGestionnaire rejouerDepotGestionnaire(DepotNoteRepository depots, UniteDeTravail unite) {
        return new RejouerDepotGestionnaire(depots, unite);
    }

    @Bean
    RecupererDepotGestionnaire recupererDepotGestionnaire(DepotNoteRepository depots, EcrituresNotes ecritures,
                                                          RecupererDepotGestionnaire.Edition edition) {
        return new RecupererDepotGestionnaire(depots, ecritures, edition);
    }

    @Bean
    RecupererDepotGestionnaire.Edition editionRecuperationDepot(PublicateurEvenements publicateur, AssemblageNotePdf assemblage,
                                                                UniteDeTravail unite) {
        return new RecupererDepotGestionnaire.Edition(publicateur, assemblage, unite);
    }

    @Bean
    DefinirDepotNotesGestionnaire definirDepotNotesGestionnaire(ParametresNotesRepository parametres) {
        return new DefinirDepotNotesGestionnaire(parametres);
    }

    @Bean
    ListerDepotsGestionnaire listerDepotsGestionnaire(DepotNoteLecture lecture) {
        return new ListerDepotsGestionnaire(lecture);
    }
}
