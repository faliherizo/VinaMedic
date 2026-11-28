package ca.vinaitsolution.vinamedic.integration.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ReceptionResultats;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatRecuVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ReceptionAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammesRecusVue;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.EnregistrementParcours;
import ca.vinaitsolution.vinamedic.parcours.application.port.RepertoireSejours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AnnulationVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CompletionVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PassageVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourRefVue;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReceptionAdministrations;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationRecueVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.TypeIdentifiantLecture;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.TypeIdentifiantVue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.TypeIdentifiantId;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Doublures des ports publiés des modules voisins (organisation, patient, parcours, laboratoire, pharmacie), observables par les tests. */
public final class PortsVoisinsFixes implements RepertoireInstallations, RepertoirePatients, EnregistrementParcours,
        TypeIdentifiantLecture, RepertoireSejours, ReceptionResultats, ReceptionAdministrations,
        ReceptionAntibiogrammes {

    public static final String PATIENT_INSCRIT = UUID.randomUUID().toString();

    private final Map<String, InstallationVue> installations = new HashMap<>();
    private final Map<String, UniteVue> unites = new HashMap<>();
    private final Map<String, List<String>> patients = new HashMap<>();
    private final List<PatientSourceVue> inscrits = new ArrayList<>();
    private final List<AdmissionVue> admissions = new ArrayList<>();
    private final List<PassageVue> passages = new ArrayList<>();
    private final List<AnnulationVue> annulations = new ArrayList<>();
    private final List<CompletionVue> completions = new ArrayList<>();
    private final Map<String, TypeIdentifiantVue> types = new HashMap<>();
    private Optional<Supplier<RuntimeException>> refusParcours = Optional.empty();
    private final Map<String, SejourRefVue> sejours = new HashMap<>();
    private final List<ResultatRecuVue> resultats = new ArrayList<>();
    private final List<AntibiogrammesRecusVue> antibiogrammes = new ArrayList<>();
    private Optional<Supplier<RuntimeException>> refusLaboratoire = Optional.empty();
    private final List<AdministrationRecueVue> administrations = new ArrayList<>();
    private Optional<Supplier<RuntimeException>> refusPharmacie = Optional.empty();
    private boolean estEnregistree = true;
    private Optional<SejourRefVue> sejourEnCours = Optional.empty();

    public void refuserLesAdministrations(Supplier<RuntimeException> refus) {
        refusPharmacie = Optional.of(refus);
    }

    /** La correspondance manquante a été ajoutée : la pharmacie accepte de nouveau les administrations. */
    public void accepterLesAdministrations() {
        refusPharmacie = Optional.empty();
    }

    /** La pharmacie répond « rien d'enregistré » (ajout déjà en vigueur, dose non donnée). */
    public void ignorerLesAdministrations() {
        estEnregistree = false;
    }

    public void sejourEnCours(SejourRefVue sejour) {
        sejourEnCours = Optional.of(sejour);
    }

    @Override
    public boolean recevoir(LocataireId locataire, AdministrationRecueVue administration) {
        refusPharmacie.ifPresent(refus -> {
            throw refus.get();
        });
        administrations.add(administration);
        return estEnregistree;
    }

    public List<AdministrationRecueVue> administrations() {
        return List.copyOf(administrations);
    }

    public void sejour(UUID installation, String numero, SejourRefVue sejour) {
        sejours.put(installation + "/" + numero, sejour);
    }

    public void refuserLesResultats(Supplier<RuntimeException> refus) {
        refusLaboratoire = Optional.of(refus);
    }

    @Override
    public Optional<SejourRefVue> parNumero(LocataireId locataire, String installationId, String numeroVisite) {
        return Optional.ofNullable(sejours.get(installationId + "/" + numeroVisite));
    }

    @Override
    public Optional<SejourRefVue> parId(LocataireId locataire, String sejourId) {
        return sejours.values().stream().filter(sejour -> sejour.id().toString().equals(sejourId)).findFirst();
    }

    @Override
    public Optional<SejourRefVue> enCoursLe(LocataireId locataire, String patientId, LocalDateTime moment) {
        return sejourEnCours;
    }

    @Override
    public void recevoir(LocataireId locataire, ResultatRecuVue resultat) {
        refusLaboratoire.ifPresent(refus -> {
            throw refus.get();
        });
        resultats.add(resultat);
    }

    public List<ResultatRecuVue> resultats() {
        return List.copyOf(resultats);
    }

    @Override
    public void recevoir(LocataireId locataire, AntibiogrammesRecusVue recus) {
        antibiogrammes.add(recus);
    }

    public List<AntibiogrammesRecusVue> antibiogrammes() {
        return List.copyOf(antibiogrammes);
    }

    public void type(String code, boolean actif) {
        types.put(code, new TypeIdentifiantVue(UUID.randomUUID(), code, Map.of("fr-CA", code), "LOCATAIRE", "AUCUNE",
                Optional.empty(), "MODEREE", 2, true, false, actif, Optional.empty()));
    }

    public void installation(UUID id, boolean active) {
        installations.put(id.toString(), new InstallationVue(id, "HULL", "Hôpital de Hull", LocalDate.parse("2020-01-01"),
                Optional.empty(), active, Optional.empty()));
    }

    public UUID unite(UUID installation, String code) {
        UUID id = UUID.randomUUID();
        unites.put(installation + "/" + code, new UniteVue(id, installation, code, "Unité " + code));
        return id;
    }

    public void patient(String codeType, String valeur, String... identifiants) {
        patients.put(codeType + "/" + valeur, List.of(identifiants));
    }

    public void refuserLeParcours(Supplier<RuntimeException> refus) {
        refusParcours = Optional.of(refus);
    }

    @Override
    public Optional<InstallationVue> installation(LocataireId locataire, String installationId) {
        return Optional.ofNullable(installations.get(installationId));
    }

    @Override
    public Optional<UniteVue> unite(LocataireId locataire, String installationId, String codeUnite) {
        return Optional.ofNullable(unites.get(installationId + "/" + codeUnite));
    }

    @Override
    public List<InstallationVue> installations(LocataireId locataire) {
        return List.copyOf(installations.values());
    }

    @Override
    public List<UniteVue> unites(LocataireId locataire) {
        return List.copyOf(unites.values());
    }

    @Override
    public List<String> rapprocher(LocataireId locataire, String codeType, String valeur) {
        return patients.getOrDefault(codeType + "/" + valeur, List.of());
    }

    @Override
    public boolean existe(LocataireId locataire, String patientId) {
        return patients.values().stream().anyMatch(identifiants -> identifiants.contains(patientId));
    }

    @Override
    public String inscrire(LocataireId locataire, PatientSourceVue patient) {
        inscrits.add(patient);
        return PATIENT_INSCRIT;
    }

    @Override
    public void admettre(LocataireId locataire, AdmissionVue admission) {
        refusParcours.ifPresent(refus -> {
            throw refus.get();
        });
        admissions.add(admission);
    }

    @Override
    public void passer(LocataireId locataire, PassageVue passage) {
        passages.add(passage);
    }

    @Override
    public void annuler(LocataireId locataire, AnnulationVue annulation) {
        annulations.add(annulation);
    }

    public List<AnnulationVue> annulations() {
        return List.copyOf(annulations);
    }

    /** ST-16 a : séjour connu s'il a été admis ici ou déclaré par {@code sejour(...)} ; la complétion est retenue. */
    @Override
    public boolean completer(LocataireId locataire, CompletionVue completion) {
        boolean connu = admissions.stream().anyMatch(admission -> admission.numeroVisite().equals(completion.numeroVisite()))
                || sejours.containsKey(completion.installationId() + "/" + completion.numeroVisite());
        if (connu) {
            completions.add(completion);
        }
        return connu;
    }

    public List<CompletionVue> completions() {
        return List.copyOf(completions);
    }

    @Override
    public List<TypeIdentifiantVue> lister(LocataireId locataire, boolean actifsSeulement) {
        return List.copyOf(types.values());
    }

    @Override
    public Optional<TypeIdentifiantVue> parCode(LocataireId locataire, String code) {
        return Optional.ofNullable(types.get(code));
    }

    @Override
    public Optional<TypeIdentifiantVue> parIdentifiant(LocataireId locataire, TypeIdentifiantId id) {
        return types.values().stream().filter(type -> type.id().equals(id.valeur())).findFirst();
    }

    public List<PatientSourceVue> inscrits() {
        return List.copyOf(inscrits);
    }

    public List<AdmissionVue> admissions() {
        return List.copyOf(admissions);
    }

    public List<PassageVue> passages() {
        return List.copyOf(passages);
    }
}
