package ca.vinaitsolution.vinamedic.intervention.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.application.port.VerificationIdentite;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.CreerModeleNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirParametresNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.GenererNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ImprimerNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ModifierModeleNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ModifierNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.SignerNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.ModeleNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.NoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.RenduNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.port.ScellementNotes;
import ca.vinaitsolution.vinamedic.intervention.application.port.TypesDocuments;
import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireParametresNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerModelesNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerTypesDocumentsGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.VerifierNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.service.AssemblageNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.service.DepotsNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.Habillage;
import ca.vinaitsolution.vinamedic.intervention.application.service.HabillageNotes;
import ca.vinaitsolution.vinamedic.intervention.application.validator.ModeleNoteValidator;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ModeleNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.NoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.adaptateur.RenduNotePdfAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur.NoteRepositoryAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.NoteDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.SignatureNoteDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.VersionNoteDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesSignatureNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementEd25519Adaptateur;
import ca.vinaitsolution.vinamedic.parcours.application.port.AdmissionsPatient;
import ca.vinaitsolution.vinamedic.patient.application.port.DonneesNotePatient;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;

/** Notes évolutives (VM-13) : sceau de la plateforme, rendu PDF, gestionnaires. */
@Configuration
public class ConfigurationNotes {

    /** Clé du coffre exigée hors développement local et essais (ADR 0054). */
    @Bean
    ScellementNotes scellementNotes(ProprietesSignatureNotes proprietes, Environment environnement) {
        return environnement.matchesProfiles("local", "test") ? ScellementEd25519Adaptateur.depuis(proprietes)
                : ScellementEd25519Adaptateur.exige(proprietes);
    }

    @Bean
    RenduNotePdf renduNotePdf(MessageSource messages, Clock horloge) throws IOException {
        return new RenduNotePdfAdaptateur(messages, new RenduNotePdfAdaptateur.Polices(police("NotoSans-Regular.ttf"),
                police("NotoSans-Bold.ttf")), horloge.getZone());
    }

    private static byte[] police(String fichier) throws IOException {
        try (InputStream flux = new ClassPathResource("polices/" + fichier).getInputStream()) {
            return flux.readAllBytes();
        }
    }

    @Bean
    NoteRepositoryAdaptateur.Depots depotsNotes(NoteDepot notes, VersionNoteDepot versions, SignatureNoteDepot signatures) {
        return new NoteRepositoryAdaptateur.Depots(notes, versions, signatures);
    }

    @Bean
    ModeleNoteValidator modeleNoteValidator(TypesDocuments typesDocuments) {
        return new ModeleNoteValidator(typesDocuments);
    }

    @Bean
    EcrituresNotes ecrituresNotes(NoteRepository notes, PublicateurEvenements publicateur, Horloge horloge, UniteDeTravail unite) {
        return new EcrituresNotes(notes, publicateur, horloge, unite);
    }

    @Bean
    HabillageNotes habillageNotes(AnnuaireAuteurs annuaire) {
        return new HabillageNotes(annuaire);
    }

    @Bean
    ListerModelesNotesGestionnaire listerModelesNotesGestionnaire(ModeleNoteLecture lecture) {
        return new ListerModelesNotesGestionnaire(lecture);
    }

    @Bean
    ListerTypesDocumentsGestionnaire listerTypesDocumentsGestionnaire(TypesDocuments typesDocuments) {
        return new ListerTypesDocumentsGestionnaire(typesDocuments);
    }

    @Bean
    CreerModeleNoteGestionnaire creerModeleNoteGestionnaire(ModeleNoteValidator validateur, ModeleNoteRepository modeles,
                                                            GenerateurIdentifiant identifiants, Horloge horloge) {
        return new CreerModeleNoteGestionnaire(validateur, modeles, identifiants, horloge);
    }

    @Bean
    ModifierModeleNoteGestionnaire modifierModeleNoteGestionnaire(ModeleNoteValidator validateur, ModeleNoteRepository modeles,
                                                                  Horloge horloge) {
        return new ModifierModeleNoteGestionnaire(validateur, modeles, horloge);
    }

    @Bean
    LireParametresNotesGestionnaire lireParametresNotesGestionnaire(ParametresNotesRepository parametres) {
        return new LireParametresNotesGestionnaire(parametres);
    }

    @Bean
    DefinirParametresNotesGestionnaire definirParametresNotesGestionnaire(ParametresNotesRepository parametres) {
        return new DefinirParametresNotesGestionnaire(parametres);
    }

    @Bean
    GenererNoteGestionnaire.Lectures lecturesGenerationNote(InterventionLecture interventions, Habillage habillage,
                                                            ModeleNoteRepository modeles) {
        return new GenererNoteGestionnaire.Lectures(interventions, habillage, modeles);
    }

    @Bean
    GenererNoteGestionnaire genererNoteGestionnaire(GenererNoteGestionnaire.Lectures lectures, EcrituresNotes ecritures,
                                                    GenerateurIdentifiant identifiants) {
        return new GenererNoteGestionnaire(lectures, ecritures, identifiants);
    }

    @Bean
    ModifierNoteGestionnaire modifierNoteGestionnaire(EcrituresNotes ecritures) {
        return new ModifierNoteGestionnaire(ecritures);
    }

    @Bean
    SignerNoteGestionnaire signerNoteGestionnaire(EcrituresNotes ecritures, VerificationIdentite identite, ScellementNotes scellement,
                                                  DepotsNotes depots) {
        return new SignerNoteGestionnaire(ecritures, identite, scellement, depots);
    }

    @Bean
    ListerNotesGestionnaire listerNotesGestionnaire(InterventionLecture interventions, NoteLecture notes) {
        return new ListerNotesGestionnaire(interventions, notes);
    }

    @Bean
    LireNoteGestionnaire lireNoteGestionnaire(NoteLecture notes, HabillageNotes habillage) {
        return new LireNoteGestionnaire(notes, habillage);
    }

    @Bean
    VerifierNoteGestionnaire verifierNoteGestionnaire(NoteRepository notes, ScellementNotes scellement, HabillageNotes habillage) {
        return new VerifierNoteGestionnaire(notes, scellement, habillage);
    }

    @Bean
    AssemblageNotePdf.Sources sourcesAssemblageNote(InterventionLecture interventions, AdmissionsPatient admissions,
                                                    DonneesNotePatient patients) {
        return new AssemblageNotePdf.Sources(interventions, admissions, patients);
    }

    @Bean
    AssemblageNotePdf.Notes notesAssemblageNote(ParametresNotesRepository parametres, TypesDocuments typesDocuments,
                                                HabillageNotes habillage) {
        return new AssemblageNotePdf.Notes(parametres, typesDocuments, habillage);
    }

    @Bean
    AssemblageNotePdf.Edition editionAssemblageNote(RenduNotePdf rendu, Horloge horloge, Clock horlogeSysteme) {
        return new AssemblageNotePdf.Edition(rendu, horloge, horlogeSysteme.getZone());
    }

    @Bean
    AssemblageNotePdf assemblageNotePdf(AssemblageNotePdf.Sources sources, AssemblageNotePdf.Notes notes,
                                        AssemblageNotePdf.Edition edition) {
        return new AssemblageNotePdf(sources, notes, edition);
    }

    @Bean
    ImprimerNoteGestionnaire imprimerNoteGestionnaire(EcrituresNotes ecritures, PublicateurEvenements publicateur,
                                                      AssemblageNotePdf assemblage) {
        return new ImprimerNoteGestionnaire(ecritures, publicateur, assemblage);
    }
}
