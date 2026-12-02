package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.VerificationIdentite;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.RenduNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.port.TypesDocuments;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentNoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.AdmissionsPatient;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionEnCoursVue;
import ca.vinaitsolution.vinamedic.patient.application.port.DonneesNotePatient;
import ca.vinaitsolution.vinamedic.patient.application.vue.DonneesNoteVue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Doublures des voisins des notes (VM-13) : types de document désignés, preuve d'identité, admission, usager, rendu capturé. */
public final class VoisinsNotes {

    public static final UUID INSTALLATION = UUID.fromString("00000000-0000-4000-8000-0000000000a1");

    private VoisinsNotes() {
    }

    /** Catalogue des types de document : NOTE-ATB (en vigueur), RETIRE (échu), une fois désigné pour le tenant. */
    public static final class Types implements TypesDocuments {

        private final Set<LocataireId> designes = new HashSet<>();

        public void designer(LocataireId locataire) {
            designes.add(locataire);
        }

        @Override
        public boolean estDesigne(LocataireId locataire) {
            return designes.contains(locataire);
        }

        @Override
        public List<ValeurInterventionVue> valeurs(LocataireId locataire) {
            return estDesigne(locataire) ? List.of(new ValeurInterventionVue("NOTE-ATB", Map.of("fr-CA", "Note d'antibiogouvernance",
                    "en-CA", "Stewardship note"), true), new ValeurInterventionVue("RETIRE", Map.of("fr-CA", "Retiré"), false)) : List.of();
        }
    }

    /** Preuve d'identité : le mot de passe « juste » est confirmé ; la méthode « externe » est indisponible ; le reste est refusé. */
    public static final class Identite implements VerificationIdentite {

        private final List<Preuve> presentees = new ArrayList<>();

        @Override
        public Resultat verifier(LocataireId locataire, Preuve preuve) {
            presentees.add(preuve);
            if ("externe".equals(preuve.methode())) {
                return Resultat.INDISPONIBLE;
            }
            return "juste".equals(preuve.motDePasse()) ? Resultat.CONFIRMEE : Resultat.REFUSEE;
        }

        public List<Preuve> presentees() {
            return List.copyOf(presentees);
        }
    }

    /** Admission en cours pour les usagers inscrits, toujours dans {@link #INSTALLATION}. */
    public static final class Admissions implements AdmissionsPatient {

        private final Set<String> admis = new HashSet<>();
        private final List<LocalDateTime> moments = new ArrayList<>();

        public void admettre(UUID patient) {
            admis.add(patient.toString());
        }

        @Override
        public Optional<AdmissionEnCoursVue> enCoursLe(LocataireId locataire, String patient, LocalDateTime moment) {
            moments.add(moment);
            return admis.contains(patient) ? Optional.of(new AdmissionEnCoursVue("V-123", INSTALLATION)) : Optional.empty();
        }

        public List<LocalDateTime> moments() {
            return List.copyOf(moments);
        }
    }

    /** Usagers connus : dossier rendu pour {@link #INSTALLATION}, NAM pour le type demandé. */
    public static final class Patients implements DonneesNotePatient {

        private final Set<String> connus = new HashSet<>();
        private final List<Optional<String>> typesDemandes = new ArrayList<>();

        public void connaitre(UUID patient) {
            connus.add(patient.toString());
        }

        @Override
        public Optional<DonneesNoteVue> donnees(LocataireId locataire, String patient, Optional<String> installation,
                                                Optional<String> typeAssuranceMaladie) {
            typesDemandes.add(typeAssuranceMaladie);
            if (!connus.contains(patient)) {
                return Optional.empty();
            }
            return Optional.of(new DonneesNoteVue("Côté", "Ève", LocalDate.parse("1940-01-01"), Map.of("fr-CA", "Féminin",
                    "en-CA", "Female"), installation.filter(INSTALLATION.toString()::equals).map(lieu -> "D-42"),
                    typeAssuranceMaladie.map(type -> "COTE40010199")));
        }

        public List<Optional<String>> typesDemandes() {
            return List.copyOf(typesDemandes);
        }
    }

    /** Rendu qui capture le document et rend ses octets. */
    public static final class Rendu implements RenduNotePdf {

        private final List<DocumentNoteVue> documents = new ArrayList<>();

        @Override
        public byte[] produire(DocumentNoteVue document) {
            documents.add(document);
            return new byte[] {'%', 'P', 'D', 'F'};
        }

        public List<DocumentNoteVue> documents() {
            return List.copyOf(documents);
        }
    }
}
