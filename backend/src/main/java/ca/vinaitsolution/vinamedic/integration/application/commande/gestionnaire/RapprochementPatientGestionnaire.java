package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.IdentifiantAbsent;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.IdentiteAmbigue;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ParametresConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.PatientTransmis;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;

import java.util.List;
import java.util.Optional;

/**
 * Rapprochement d'identité commun aux messages ADT et ORU (ST-01, règle 4) : par le dossier, puis par l'identifiant provincial
 * (types configurés sur le connecteur) ; inscription si aucun patient ne correspond ; une ambiguïté n'est jamais tranchée.
 */
public class RapprochementPatientGestionnaire {

    private final RepertoirePatients patients;

    public RapprochementPatientGestionnaire(RepertoirePatients patients) {
        this.patients = patients;
    }

    /** Identifiant du patient rapproché ou inscrit. */
    public String rapprocher(Connecteur connecteur, PatientTransmis transmis) {
        ParametresConnecteur parametres = connecteur.parametres();
        List<PatientSourceVue.Identifiant> identifiants = transmis.identifiants().stream()
                .flatMap(identifiant -> parametres.typeDe(identifiant.codeHl7()).stream()
                        .map(type -> new PatientSourceVue.Identifiant(type, Optional.of(parametres.installation().toString())
                                .filter(installation -> type.equals(parametres.typeDossier())), identifiant.valeur())))
                .toList();
        if (identifiants.isEmpty()) {
            throw new IdentifiantAbsent();
        }
        for (PatientSourceVue.Identifiant identifiant : identifiants) {
            List<String> trouves = patients.rapprocher(connecteur.locataire(), identifiant.codeType(), identifiant.valeur());
            if (trouves.size() > 1) {
                throw new IdentiteAmbigue();
            }
            if (trouves.size() == 1) {
                return trouves.getFirst();
            }
        }
        return patients.inscrire(connecteur.locataire(), new PatientSourceVue(transmis.nom(), transmis.prenom(),
                transmis.naissance().orElse(null), identifiants,
                transmis.sexe().map(code -> new PatientSourceVue.Sexe(parametres.systemeSource(), code))));
    }
}
