package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.decision.application.port.TraitementAlertes;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Doublures des voisins du module intervention : catalogues désignés, répertoire des patients, alertes traitées (refus à
 * programmer), publications et unité de travail comptées. L'unité exécute le traitement sans transaction : les essais
 * d'atomicité vivent sur PostgreSQL ({@code InterventionsControllerTest}).
 */
public final class VoisinsIntervention {

    private VoisinsIntervention() {
    }

    /**
     * Catalogues désignés par tenant (contrat {@code CataloguesInterventionContrat}) : DESESCALADE, ARRET (en vigueur), ANCIEN
     * (retiré) ; ACCEPTEE, REFUSEE.
     */
    public static final class Catalogues implements CataloguesIntervention {

        private final Set<LocataireId> designes = new HashSet<>();

        public void designer(LocataireId locataire) {
            designes.add(locataire);
        }

        public void retirerDesignation(LocataireId locataire) {
            designes.remove(locataire);
        }

        @Override
        public boolean sontDesignes(LocataireId locataire) {
            return designes.contains(locataire);
        }

        @Override
        public List<ValeurInterventionVue> types(LocataireId locataire) {
            return sontDesignes(locataire) ? List.of(new ValeurInterventionVue("DESESCALADE", Map.of("fr-CA", "Désescalade"), true),
                    new ValeurInterventionVue("ARRET", Map.of("fr-CA", "Arrêt"), true),
                    new ValeurInterventionVue("ANCIEN", Map.of("fr-CA", "Ancien"), false)) : List.of();
        }

        @Override
        public List<ValeurInterventionVue> resultats(LocataireId locataire) {
            return sontDesignes(locataire) ? List.of(new ValeurInterventionVue("ACCEPTEE", Map.of("fr-CA", "Acceptée"), true),
                    new ValeurInterventionVue("REFUSEE", Map.of("fr-CA", "Refusée"), true)) : List.of();
        }
    }

    /** Répertoire des patients : seuls les patients inscrits existent. */
    public static final class Patients implements RepertoirePatients {

        private final Set<String> connus = new HashSet<>();

        public void inscrire(String patient) {
            connus.add(patient);
        }

        @Override
        public List<String> rapprocher(LocataireId locataire, String codeType, String valeur) {
            return List.of();
        }

        @Override
        public String inscrire(LocataireId locataire, PatientSourceVue patient) {
            throw new UnsupportedOperationException("Hors du périmètre des interventions");
        }

        @Override
        public boolean existe(LocataireId locataire, String patientId) {
            return connus.contains(patientId);
        }
    }

    /**
     * Espion du port {@code TraitementAlertes} (non une doublure de contrat : le contrat s'exécute contre l'adaptateur publié de
     * decision, en mémoire et sur PostgreSQL) : chaque appel est retenu, un refus programmé est levé.
     */
    public static final class Alertes implements TraitementAlertes {

        private final List<String> traitees = new ArrayList<>();
        private RuntimeException refus;

        public void refuser(RuntimeException exception) {
            refus = exception;
        }

        public List<String> traitees() {
            return List.copyOf(traitees);
        }

        @Override
        public void traiter(LocataireId locataire, String alerteId, String patientId, Modification modification) {
            if (refus != null) {
                throw refus;
            }
            traitees.add(alerteId + "|" + patientId + "|" + modification.versionLue().numero() + "|" + modification.auteur().sujet());
        }
    }

    /** Événements publiés, dans l'ordre. */
    public static final class Publications implements PublicateurEvenements {

        private final List<EvenementDomaine> evenements = new ArrayList<>();

        @Override
        public void publier(EvenementDomaine evenement) {
            evenements.add(evenement);
        }

        public List<EvenementDomaine> evenements() {
            return List.copyOf(evenements);
        }
    }

    /** Unité de travail comptée. */
    public static final class Unite implements UniteDeTravail {

        private int executions;

        @Override
        public <T> T executer(Supplier<T> traitement) {
            executions++;
            return traitement.get();
        }

        public int executions() {
            return executions;
        }
    }
}
