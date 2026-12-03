package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CachetPdf;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.RenduNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.port.TypesDocuments;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentNoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.SignatureNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VersionNote;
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
 * PDF d'une version de note (EF-16, ADR 0054 ; VM-13c) : l'admission en cours à la consignation de l'intervention, l'usager (dossier
 * de l'installation du séjour, NAM du type désigné), le type de document, le texte de la version et sa signature sont assemblés puis
 * rendus ; une version signée reçoit le cachet de l'établissement si le tenant signe ainsi (VM-13d). La consignation de la divulgation
 * revient à l'appelant, avant l'appel (impression, dépôt).
 */
public class AssemblageNotePdf {

    /** Lectures des autres modules : intervention, admission, usager. */
    public record Sources(InterventionLecture interventions, AdmissionsPatient admissions, DonneesNotePatient patients) {
    }

    /** Lectures propres aux notes : paramètres, types de document, nommage des signataires. */
    public record Notes(ParametresNotesRepository parametres, TypesDocuments typesDocuments, HabillageNotes habillage) {
    }

    /** Rendu, cachet de l'établissement (VM-13d), horloge et fuseau de la plateforme. */
    public record Edition(RenduNotePdf rendu, CachetPdf cachet, Horloge horloge, ZoneId fuseau) {
    }

    /** Ce qui a été rendu (pour les métadonnées d'un dépôt) et le PDF ; jamais comparé, jamais journalisé. */
    public record Produit(DocumentNoteVue document, byte[] pdf) {

        @Override
        public String toString() {
            return "Produit[" + document + "]";
        }
    }

    private final Sources sources;
    private final Notes notes;
    private final Edition edition;

    public AssemblageNotePdf(Sources sources, Notes notes, Edition edition) {
        this.sources = sources;
        this.notes = notes;
        this.edition = edition;
    }

    /** PDF de la version {@code no} de la note, avec la signature de cette version s'il y en a une. */
    public Produit produire(LocataireId locataire, NoteEvolutive note, int no, String langue) {
        VersionNote version = note.versions().stream().filter(candidate -> candidate.no() == no).findFirst()
                .orElseThrow(NoteIntrouvable::new);
        UUID patient = note.identite().patient().valeur();
        InterventionResumeVue intervention = sources.interventions().parId(locataire, note.identite().intervention())
                .orElseThrow(NoteIntrouvable::new).resume();
        Optional<AdmissionEnCoursVue> admission = sources.admissions().enCoursLe(locataire, patient.toString(),
                LocalDateTime.ofInstant(intervention.consignation().le(), edition.fuseau()));
        DonneesNoteVue usager = sources.patients().donnees(locataire, patient.toString(),
                        admission.map(lue -> lue.installationId().toString()),
                        notes.parametres().lire(locataire).typeAssuranceMaladie().map(UUID::toString))
                .orElseThrow(NoteIntrouvable::new);
        DocumentNoteVue document = document(new Cible(locataire, note, version, langue), usager, admission);
        byte[] pdf = edition.rendu().produire(document);
        return new Produit(document, document.signature().isPresent() ? edition.cachet().apposer(locataire, pdf) : pdf);
    }

    /** La version rendue, sa note, son tenant et la langue du document. */
    private record Cible(LocataireId locataire, NoteEvolutive note, VersionNote version, String langue) {
    }

    private DocumentNoteVue document(Cible cible, DonneesNoteVue usager, Optional<AdmissionEnCoursVue> admission) {
        String langue = cible.langue();
        String code = cible.note().identite().typeDocument().code();
        String libelle = notes.typesDocuments().valeurs(cible.locataire()).stream().filter(valeur -> valeur.code().equals(code))
                .findFirst().map(valeur -> enLangue(valeur.libelles(), langue, code)).orElse(code);
        Optional<DocumentNoteVue.Signature> signature = cible.note().signatures().stream()
                .filter(signee -> signee.version() == cible.version().no()).findFirst()
                .map(signee -> signature(cible.locataire(), signee));
        return new DocumentNoteVue(new DocumentNoteVue.Usager(usager.dossier(), admission.map(AdmissionEnCoursVue::numeroVisite),
                usager.assuranceMaladie(), usager.nom(), usager.prenom(), usager.dateNaissance(),
                Optional.of(usager.sexe()).filter(libelles -> !libelles.isEmpty()).map(libelles -> enLangue(libelles, langue, ""))),
                new DocumentNoteVue.TypeDocument(code, libelle), cible.version().contenu().valeur(), signature,
                new DocumentNoteVue.Edition(langue, edition.horloge().maintenant(), cible.version().no()));
    }

    private DocumentNoteVue.Signature signature(LocataireId locataire, SignatureNote signee) {
        var vue = notes.habillage().signature(locataire, HabillageNotes.vue(signee));
        return new DocumentNoteVue.Signature(vue.signataire().nomAffiche().orElse(vue.signataire().sujet()), signee.le(),
                signee.version(), signee.scelle().empreinte());
    }

    private static String enLangue(Map<String, String> libelles, String langue, String aDefaut) {
        return libelles.getOrDefault(langue, libelles.getOrDefault("fr-CA", aDefaut));
    }
}
