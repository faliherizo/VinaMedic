package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.IdentifiantAbsent;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.IdentiteAmbigue;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.PatientNonRapproche;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ParametresConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.PatientTransmis;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;

import java.util.List;
import java.util.Optional;

/**
 * Rapprochement d'identité commun aux messages ADT et ORU (ST-01, règle 4) : par le dossier, puis par l'identifiant provincial
 * (types configurés sur le connecteur) ; inscription si aucun patient ne correspond (ADT, ORU), quarantaine pour la pharmacie ; une ambiguïté n'est jamais tranchée.
 */
public class RapprochementPatientGestionnaire {

    private final RepertoirePatients patients;

    public RapprochementPatientGestionnaire(RepertoirePatients patients) {
        this.patients = patients;
    }

    /** Identifiant du patient rapproché ou inscrit (ADT, ORU). */
    public String rapprocher(Connecteur connecteur, PatientTransmis transmis) {
        List<PatientSourceVue.Identifiant> identifiants = identifiants(connecteur, transmis);
        return trouve(connecteur, identifiants).orElseGet(() -> patients.inscrire(connecteur.locataire(),
                new PatientSourceVue(transmis.nom(), transmis.prenom(), transmis.naissance().orElse(null), identifiants,
                        transmis.sexe().map(code -> new PatientSourceVue.Sexe(connecteur.parametres().systemeSource(), code)))));
    }

    /**
     * Identifiant du patient rapproché, sans jamais l'inscrire (pharmacie, VM-04) : une administration d'un usager inconnu met le
     * message en quarantaine plutôt que de créer un dossier à partir d'une ordonnance.
     */
    public String exigerConnu(Connecteur connecteur, PatientTransmis transmis) {
        return trouve(connecteur, identifiants(connecteur, transmis)).orElseThrow(PatientNonRapproche::new);
    }

    private static List<PatientSourceVue.Identifiant> identifiants(Connecteur connecteur, PatientTransmis transmis) {
        ParametresConnecteur parametres = connecteur.parametres();
        List<PatientSourceVue.Identifiant> identifiants = transmis.identifiants().stream()
                .flatMap(identifiant -> parametres.typeDe(identifiant.codeHl7()).stream()
                        .map(type -> new PatientSourceVue.Identifiant(type, Optional.of(parametres.installation().toString())
                                .filter(installation -> type.equals(parametres.typeDossier())), identifiant.valeur())))
                .toList();
        if (identifiants.isEmpty()) {
            throw new IdentifiantAbsent();
        }
        return identifiants;
    }

    private Optional<String> trouve(Connecteur connecteur, List<PatientSourceVue.Identifiant> identifiants) {
        for (PatientSourceVue.Identifiant identifiant : identifiants) {
            List<String> trouves = patients.rapprocher(connecteur.locataire(), identifiant.codeType(), identifiant.valeur());
            if (trouves.size() > 1) {
                throw new IdentiteAmbigue();
            }
            if (trouves.size() == 1) {
                return Optional.of(trouves.getFirst());
            }
        }
        return Optional.empty();
    }
}
