package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.HistoriqueResultats;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatHistoriqueVue;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Doublures des ports voisins de la microbiologie (laboratoire, référentiel, pharmacie, patient), réglées par l'essai, pour un
 * seul tenant : un autre tenant n'y trouve ni résultat ni code d'observation (contrats des ports publiés du laboratoire).
 */
public final class VoisinsMicrobiologie implements CataloguesLaboratoire, HistoriqueResultats, DesignationsCatalogues,
        ValeursCatalogue, ReferentielAntimicrobiens, RepertoirePatients, ModulesInactifs {

    private final Map<String, List<ValeurCatalogueVue>> valeurs = new HashMap<>();
    private final Map<String, ValeurCatalogueVue> correspondances = new HashMap<>();
    private final Map<String, AntimicrobienPublieVue> antimicrobiens = new HashMap<>();
    private final Map<String, ResultatHistoriqueVue> resultats = new HashMap<>();
    private final Set<String> patients = new HashSet<>();
    private final List<String> codesOrganisme = new ArrayList<>();
    private final Set<String> inactifs = new HashSet<>();
    private Optional<String> organismes = Optional.empty();
    private Optional<String> specimens = Optional.empty();
    private Optional<UUID> antibiotiques = Optional.empty();
    private final LocataireId locataire;

    public VoisinsMicrobiologie(LocataireId locataire) {
        this.locataire = locataire;
    }

    public UUID catalogueOrganismes() {
        UUID catalogue = UUID.randomUUID();
        organismes = Optional.of(catalogue.toString());
        codesOrganisme.add("11475-1");
        return catalogue;
    }

    /** Désigne un catalogue des spécimens du laboratoire (VM-14). */
    public UUID catalogueSpecimens() {
        UUID catalogue = UUID.randomUUID();
        specimens = Optional.of(catalogue.toString());
        return catalogue;
    }

    public UUID catalogueAntibiotiques() {
        UUID catalogue = UUID.randomUUID();
        antibiotiques = Optional.of(catalogue);
        return catalogue;
    }

    /** Valeur du catalogue et sa correspondance depuis ce code source ; rend l'identifiant de la valeur. */
    public UUID valeur(UUID catalogue, String code, String codeSource) {
        ValeurCatalogueVue valeur = new ValeurCatalogueVue(UUID.randomUUID(), catalogue, code, Map.of("fr-CA", code), 1,
                LocalDate.parse("2020-01-01"), Optional.empty(), true, false);
        valeurs.computeIfAbsent(catalogue.toString(), cle -> new ArrayList<>()).add(valeur);
        correspondances.put(catalogue + "/" + codeSource, valeur);
        return valeur.id();
    }

    /** Valeur de cet identifiant dans le catalogue, sans correspondance (VM-14) ; {@code enVigueur} faux : retirée des choix. */
    public void valeurFixe(UUID catalogue, UUID id, String code, boolean enVigueur) {
        valeurs.computeIfAbsent(catalogue.toString(), cle -> new ArrayList<>()).add(new ValeurCatalogueVue(id, catalogue, code,
                Map.of("fr-CA", code), 1, LocalDate.parse("2020-01-01"), Optional.empty(), enVigueur, false));
    }

    public void antimicrobien(String code, String abreviation) {
        antimicrobien(code, abreviation, "J01CR05");
    }

    /** Antimicrobien de ce code ATC ; la classe est son niveau 4 (VM-14). */
    public void antimicrobien(String code, String abreviation, String codeAtc) {
        antimicrobiens.put(code, new AntimicrobienPublieVue(UUID.randomUUID(), code, Map.of("fr-CA", code, "en-CA", code),
                abreviation, codeAtc, codeAtc.substring(0, 5)));
    }

    public void resultat(String systemeSource, String identifiantSource, ResultatHistoriqueVue resultat) {
        resultats.put(systemeSource + "/" + identifiantSource, resultat);
    }

    public void codesObservation(List<String> codes) {
        codesOrganisme.addAll(codes);
    }

    public void patient(UUID patient) {
        patients.add(patient.toString());
    }

    public void desactiver(String module) {
        inactifs.add(module);
    }

    @Override
    public Set<String> modulesInactifs(LocataireId locataire) {
        return Set.copyOf(inactifs);
    }

    @Override
    public Optional<String> catalogueOrganismes(LocataireId locataire) {
        return organismes;
    }

    @Override
    public Optional<String> catalogueSpecimens(LocataireId locataire) {
        return specimens;
    }

    @Override
    public List<String> codesObservationOrganisme(LocataireId demande) {
        return locataire.equals(demande) ? List.copyOf(codesOrganisme) : List.of();
    }

    @Override
    public List<ResultatHistoriqueVue> prelevesEntre(LocataireId locataire, LocalDateTime debut, LocalDateTime fin, int limite) {
        return List.of();
    }

    @Override
    public Map<UUID, List<UUID>> organismes(LocataireId locataire, Set<UUID> identifiants) {
        return Map.of();
    }

    @Override
    public Optional<ResultatHistoriqueVue> parOrigine(LocataireId demande, String systemeSource, String identifiantSource) {
        return Optional.ofNullable(resultats.get(systemeSource + "/" + identifiantSource)).filter(vue -> locataire.equals(demande));
    }

    @Override
    public Optional<UUID> designe(LocataireId locataire, String role) {
        return "microbiologie.antibiotiques".equals(role) ? antibiotiques : Optional.empty();
    }

    @Override
    public List<CatalogueVue> catalogues(LocataireId locataire) {
        return List.of();
    }

    @Override
    public Optional<CatalogueVue> catalogue(LocataireId locataire, String catalogueId) {
        return Optional.empty();
    }

    @Override
    public List<ValeurCatalogueVue> valeurs(LocataireId locataire, String catalogueId) {
        return valeurs.getOrDefault(catalogueId, List.of());
    }

    @Override
    public Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, String catalogueId, String systemeSource,
                                                 String codeSource) {
        return Optional.ofNullable(correspondances.get(catalogueId + "/" + codeSource));
    }

    @Override
    public Optional<AntimicrobienPublieVue> parCode(LocataireId locataire, String code) {
        return Optional.ofNullable(antimicrobiens.get(code));
    }

    @Override
    public Optional<DddVue> dddEnVigueur(LocataireId locataire, String code, String voie, LocalDate jour) {
        return Optional.empty();
    }

    @Override
    public boolean estSousSurveillance(LocataireId locataire, String code, LocalDate jour) {
        return false;
    }

    @Override
    public List<String> rapprocher(LocataireId locataire, String codeType, String valeur) {
        return List.of();
    }

    @Override
    public String inscrire(LocataireId locataire, PatientSourceVue patient) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean existe(LocataireId locataire, String patientId) {
        return patients.contains(patientId);
    }
}
