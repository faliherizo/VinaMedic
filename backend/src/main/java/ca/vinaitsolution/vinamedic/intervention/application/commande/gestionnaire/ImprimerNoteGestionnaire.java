package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.RenduNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.port.TypesDocuments;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ImprimerNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.HabillageNotes;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentNoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteImprimee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.parcours.application.port.AdmissionsPatient;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionEnCoursVue;
import ca.vinaitsolution.vinamedic.patient.application.port.DonneesNotePatient;
import ca.vinaitsolution.vinamedic.patient.application.vue.DonneesNoteVue;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Impression d'une note (EF-16, ADR 0054) : une écriture au journal de consultation, puis le PDF. La divulgation est consignée d'abord (événement synchrone : s'il échoue, rien n'est lu ni rendu) ;
 * puis l'admission en cours à la consignation de l'intervention, l'usager (dossier de l'installation du séjour, NAM du type désigné),
 * le type de document et la mention de signature de la version courante sont assemblés et rendus.
 */
public class ImprimerNoteGestionnaire {

    /** Lectures des autres modules : intervention, admission, usager. */
    public record Sources(InterventionLecture interventions, AdmissionsPatient admissions, DonneesNotePatient patients) {
    }

    /** Lectures propres aux notes : notes, paramètres, types de document, nommage des signataires. */
    public record Notes(EcrituresNotes notes, ParametresNotesRepository parametres, TypesDocuments typesDocuments,
                        HabillageNotes habillage) {
    }

    /** Rendu, publication de la consignation, horloge et fuseau de la plateforme. */
    public record Edition(RenduNotePdf rendu, PublicateurEvenements publicateur, Horloge horloge, ZoneId fuseau) {
    }

    private final Sources sources;
    private final Notes notes;
    private final Edition edition;

    public ImprimerNoteGestionnaire(Sources sources, Notes notes, Edition edition) {
        this.sources = sources;
        this.notes = notes;
        this.edition = edition;
    }

    public byte[] traiter(ImprimerNoteCommande commande) {
        LocataireId locataire = commande.locataire();
        NoteEvolutive note = notes.notes().charger(locataire, commande.id());
        UUID patient = note.identite().patient().valeur();
        edition.publicateur().publier(new NoteImprimee(locataire, commande.acteur(), note.identite().id().valeur(), patient));
        InterventionResumeVue intervention = sources.interventions().parId(locataire, note.identite().intervention())
                .orElseThrow(NoteIntrouvable::new).resume();
        Optional<AdmissionEnCoursVue> admission = sources.admissions().enCoursLe(locataire, patient.toString(),
                LocalDateTime.ofInstant(intervention.consignation().le(), edition.fuseau()));
        DonneesNoteVue usager = sources.patients().donnees(locataire, patient.toString(),
                        admission.map(lue -> lue.installationId().toString()),
                        notes.parametres().lire(locataire).typeAssuranceMaladie().map(UUID::toString))
                .orElseThrow(NoteIntrouvable::new);
        return edition.rendu().produire(document(commande, note, usager, admission));
    }

    private DocumentNoteVue document(ImprimerNoteCommande commande, NoteEvolutive note, DonneesNoteVue usager,
                                     Optional<AdmissionEnCoursVue> admission) {
        String langue = commande.langue();
        String code = note.identite().typeDocument().code();
        String libelle = notes.typesDocuments().valeurs(commande.locataire()).stream().filter(valeur -> valeur.code().equals(code))
                .findFirst().map(valeur -> enLangue(valeur.libelles(), langue, code)).orElse(code);
        Optional<DocumentNoteVue.Signature> signature = note.signatureCourante().map(signee -> {
            var vue = notes.habillage().signature(commande.locataire(), HabillageNotes.vue(signee));
            return new DocumentNoteVue.Signature(vue.signataire().nomAffiche().orElse(vue.signataire().sujet()), signee.le(),
                    signee.version(), signee.scelle().empreinte());
        });
        return new DocumentNoteVue(new DocumentNoteVue.Usager(usager.dossier(), admission.map(AdmissionEnCoursVue::numeroVisite),
                usager.assuranceMaladie(), usager.nom(), usager.prenom(), usager.dateNaissance(),
                Optional.of(usager.sexe()).filter(libelles -> !libelles.isEmpty()).map(libelles -> enLangue(libelles, langue, ""))),
                new DocumentNoteVue.TypeDocument(code, libelle), note.courante().contenu().valeur(), signature,
                new DocumentNoteVue.Edition(langue, edition.horloge().maintenant(), note.courante().no()));
    }

    private static String enLangue(Map<String, String> libelles, String langue, String aDefaut) {
        return libelles.getOrDefault(langue, libelles.getOrDefault("fr-CA", aDefaut));
    }
}
