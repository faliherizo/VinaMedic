package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.ContexteClinique;
import ca.vinaitsolution.vinamedic.decision.application.port.EchellePriorites;
import ca.vinaitsolution.vinamedic.decision.application.vue.PrioriteVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.MesureSuivie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ResultatAntibiogramme;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Doublures des voisins du dépistage, réglées par l'essai : échelle de priorité, contexte clinique de chaque usager,
 * référentiel des antimicrobiens, modules inactifs, publication des événements, annuaire des auteurs.
 */
public final class VoisinsDecision implements EchellePriorites, ContexteClinique, ReferentielAntimicrobiens,
        ModulesInactifs, PublicateurEvenements, AnnuaireAuteurs {

    private final List<PrioriteVue> echelle = new ArrayList<>();
    private boolean echelleDesignee = true;
    private final Map<PatientRef, List<Prise>> prises = new HashMap<>();
    private final Map<PatientRef, List<ResultatAntibiogramme>> antibiogrammes = new HashMap<>();
    private final Map<PatientRef, List<ActeChirurgical>> actes = new HashMap<>();
    private final Map<PatientRef, List<MesureSuivie>> mesures = new HashMap<>();
    private int contextesLus;
    private final Set<String> molecules = new HashSet<>();
    private final Set<String> inactifs = new HashSet<>();
    private final Map<String, String> noms = new HashMap<>();
    private final List<EvenementDomaine> publies = new ArrayList<>();

    public VoisinsDecision() {
        echelle.add(new PrioriteVue("URGENTE", 1, Map.of("fr-CA", "Urgente", "en-CA", "Urgent")));
        echelle.add(new PrioriteVue("FAIBLE", 2, Map.of("fr-CA", "Faible")));
        molecules.add("MERO");
        molecules.add("VANCO");
        molecules.add("CEFTRI");
    }

    public VoisinsDecision sansEchelle() {
        echelleDesignee = false;
        echelle.clear();
        return this;
    }

    public VoisinsDecision prises(PatientRef patient, List<Prise> donnees) {
        prises.put(patient, List.copyOf(donnees));
        return this;
    }

    /** Chirurgies de l'usager (VM-11), rendues avec son contexte clinique. */
    /** Mesures suivies récentes de l'usager (VM-17). */
    public VoisinsDecision mesures(PatientRef patient, List<MesureSuivie> donnees) {
        mesures.put(patient, List.copyOf(donnees));
        return this;
    }

    public VoisinsDecision actes(PatientRef patient, List<ActeChirurgical> donnees) {
        actes.put(patient, List.copyOf(donnees));
        return this;
    }

    /** Nombre de contextes cliniques lus (VM-11 : un contexte par usager et jour). */
    public int contextesLus() {
        return contextesLus;
    }

    public VoisinsDecision antibiogrammes(PatientRef patient, List<ResultatAntibiogramme> donnees) {
        antibiogrammes.put(patient, List.copyOf(donnees));
        return this;
    }

    public VoisinsDecision inactif(String module) {
        inactifs.add(module);
        return this;
    }

    public VoisinsDecision nom(String sujet, String nomAffiche) {
        noms.put(sujet, nomAffiche);
        return this;
    }

    public List<EvenementDomaine> publies() {
        return List.copyOf(publies);
    }

    @Override
    public boolean estDesignee(LocataireId locataire) {
        return echelleDesignee;
    }

    @Override
    public List<PrioriteVue> priorites(LocataireId locataire) {
        return List.copyOf(echelle);
    }

    @Override
    public ContexteUsager contexte(LocataireId locataire, PatientRef patient, LocalDate jour) {
        contextesLus++;
        return new ContexteUsager(patient, jour, prises.getOrDefault(patient, List.of()),
                antibiogrammes.getOrDefault(patient, List.of()), actes.getOrDefault(patient, List.of()),
                mesures.getOrDefault(patient, List.of()));
    }

    @Override
    public Optional<AntimicrobienPublieVue> parCode(LocataireId locataire, String code) {
        return Optional.of(code).filter(molecules::contains).map(connu -> new AntimicrobienPublieVue(UUID.randomUUID(), connu,
                Map.of("fr-CA", connu), connu, "J01DH02", "J01DH"));
    }

    @Override
    public Optional<DddVue> dddEnVigueur(LocataireId locataire, String code, String voie, LocalDate jour) {
        return Optional.empty();
    }

    @Override
    public boolean estSousSurveillance(LocataireId locataire, String code, LocalDate jour) {
        return molecules.contains(code);
    }

    @Override
    public Set<String> modulesInactifs(LocataireId locataire) {
        return Set.copyOf(inactifs);
    }

    @Override
    public void publier(EvenementDomaine evenement) {
        publies.add(evenement);
    }

    @Override
    public Optional<String> nomAffiche(LocataireId locataire, Acteur auteur) {
        return Optional.ofNullable(noms.get(auteur.sujet()));
    }
}
