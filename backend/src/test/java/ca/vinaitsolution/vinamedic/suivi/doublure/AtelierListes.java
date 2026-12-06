package ca.vinaitsolution.vinamedic.suivi.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CleAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PrioriteAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.doublure.AlertesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.decision.doublure.ReglesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.ResumesAlertesMemoire;
import ca.vinaitsolution.vinamedic.identite.doublure.AnnuaireAuteursMemoire;
import ca.vinaitsolution.vinamedic.identite.doublure.PersonnesHabiliteesMemoire;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.PatientsConnus;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteClinique;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ProfilAdmission;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejourRepositoryMemoire;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejoursEnCoursMemoire;
import ca.vinaitsolution.vinamedic.suivi.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.suivi.application.service.CompositionUsagersListe;
import ca.vinaitsolution.vinamedic.suivi.application.service.EcritureSuivi;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.service.ResponsablesSuivi;
import ca.vinaitsolution.vinamedic.suivi.application.service.SourcesListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FuseauPlateforme;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.MAINTENANT;

/**
 * Atelier des essais d'application des listes de travail (VM-09) : doublures des dépôts du module, des ports publiés lus (parcours,
 * decision, organisation, identite, patient) et des ports communs, horloge réglable au 2026-11-20 15 h UTC.
 */
public final class AtelierListes {

    public static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-20");

    public final LocataireId locataire = new LocataireId(UUID.randomUUID());
    public final ListesTravailMemoire depots = new ListesTravailMemoire();
    public final SejourRepositoryMemoire sejours = new SejourRepositoryMemoire();
    public final ReglesMemoire regles = new ReglesMemoire();
    public final AlertesMemoire alertes = new AlertesMemoire(regles);
    public final StructureMemoire structure = new StructureMemoire(locataire);
    public final AnnuaireAuteursMemoire annuaire = new AnnuaireAuteursMemoire();
    public final PersonnesHabiliteesMemoire personnes = new PersonnesHabiliteesMemoire();
    public final Set<String> patients = new HashSet<>();
    public final Set<String> inactifs = new HashSet<>();
    public final List<EvenementDomaine> publies = new ArrayList<>();
    public final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private Optional<Set<UUID>> autorisees = Optional.empty();
    /** Permissions des destinataires de suivi, par sujet ; par défaut, la gestion des listes sur tout le tenant. */
    public final java.util.Map<String, ca.vinaitsolution.vinamedic.commun.application.vue.PermissionsEffectivesVue> permissionsDes =
            new java.util.HashMap<>();
    private static final ca.vinaitsolution.vinamedic.commun.application.vue.PermissionsEffectivesVue TOUT_LE_TENANT =
            new ca.vinaitsolution.vinamedic.commun.application.vue.PermissionsEffectivesVue(Set.of("suivi.listes-travail.gerer"), Map.of());

    public final PorteeUtilisateur utilisateur = permission -> autorisees;
    public final ModulesInactifs modules = locataire -> Set.copyOf(inactifs);
    public final UniteDeTravail unite = new UniteDeTravail() {
        @Override
        public <T> T executer(java.util.function.Supplier<T> traitement) {
            return traitement.get();
        }
    };
    public final PorteeListes portee = new PorteeListes(depots, structure, utilisateur);
    public final CompositionUsagersListe composition = new CompositionUsagersListe(new SourcesListe(new SejoursEnCoursMemoire(sejours),
            depots, new ResumesAlertesMemoire(alertes), modules), portee, horloge, new FuseauPlateforme(ZoneOffset.UTC));
    public final ResponsablesSuivi responsables = new ResponsablesSuivi(depots, annuaire);
    public final EcritureSuivi ecriture = new EcritureSuivi(depots, unite, publies::add);
    public final PatientsConnus repertoire = new PatientsConnus(patients);
    public final ca.vinaitsolution.vinamedic.suivi.application.service.PorteeUsagers usagers =
            new ca.vinaitsolution.vinamedic.suivi.application.service.PorteeUsagers(repertoire, utilisateur, new SejoursEnCoursMemoire(sejours),
                    (locataire, sujet) -> permissionsDes.getOrDefault(sujet, TOUT_LE_TENANT));

    /** L'utilisateur n'a la permission de gérer les listes que dans ces installations. */
    public void restreindreA(UUID... installations) {
        autorisees = Optional.of(Set.of(installations));
    }

    /** Usager du tenant admis dans l'unité à cette heure (spécialité, motif, sexe et âge facultatifs) ; rend son identifiant. */
    public UUID admettre(UUID unite, UUID installation, String admission, Clinique clinique) {
        UUID patient = UUID.randomUUID();
        patients.add(patient.toString());
        Sejour sejour = Sejour.admettre(new SejourId(UUID.randomUUID()), locataire, new ContexteSejour(
                        new ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef(patient), new InstallationRef(installation),
                        new NumeroVisite("V-" + patient.toString().substring(0, 8))),
                new Mouvement(new UniteRef(unite), LocalDateTime.parse(admission), NatureMouvement.ADMISSION));
        sejour.completerContexte(new ContexteClinique(clinique.medecin().map(code -> new ContexteClinique.Medecin(
                new CodeSource("ADT", code), "Dr " + code)), clinique.specialite().map(code -> new CodeSource("ADT", code)),
                clinique.motif().map(code -> new CodeSource("ADT", code)), Optional.empty()));
        sejour.fixerProfil(new ProfilAdmission(clinique.sexe().map(code -> new CodeSource("ADT", code)), clinique.age()));
        sejours.ajouter(sejour);
        return patient;
    }

    /** Sort le dernier séjour de cet usager. */
    public void sortir(UUID patient, String moment) {
        Sejour sejour = sejours.tous().stream().filter(candidat -> candidat.contexte().patient().valeur().equals(patient)).findFirst()
                .orElseThrow();
        sejour.sortir(LocalDateTime.parse(moment));
        sejours.mettreAJour(sejour);
    }

    /** Usager du tenant sans séjour ; rend son identifiant. */
    public UUID usagerSansSejour() {
        UUID patient = UUID.randomUUID();
        patients.add(patient.toString());
        return patient;
    }

    /** Alerte ouverte, émise aujourd'hui, de ce rang de priorité, pour l'usager (une règle par alerte). */
    public void alerter(UUID patient, int rang) {
        RegleDepistage regle = DecisionFabrique.brouillon(locataire, "R-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(java.util.Locale.ROOT),
                DecisionFabrique.dureeMax(7, AUJOURDHUI));
        regles.ajouter(regle);
        alertes.ajouter(Alerte.emettre(new Alerte.Identite(new AlerteId(UUID.randomUUID()), new CleAlerte(locataire,
                new PatientRef(patient), regle.id())), new Emission(1, TypeCritere.DUREE_DEPASSEE, new PrioriteAlerte("P" + rang, rang),
                new Motif("decision.motif.duree-depassee", Map.of("molecule", "MERO")), DecisionFabrique.SUGGESTION), AUJOURDHUI,
                MAINTENANT));
    }

    /** Contexte clinique d'une admission ; médecin traitant (code ADT) facultatif. */
    public record Clinique(Optional<String> specialite, Optional<String> motif, Optional<String> sexe, Optional<Integer> age,
                           Optional<String> medecin) {

        public static final Clinique AUCUNE = new Clinique(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty());

        public static Clinique de(String specialite, String motif, String sexe, int age) {
            return new Clinique(Optional.of(specialite), Optional.of(motif), Optional.of(sexe), Optional.of(age), Optional.empty());
        }

        public Clinique suiviPar(String codeMedecin) {
            return new Clinique(specialite, motif, sexe, age, Optional.of(codeMedecin));
        }
    }
}
