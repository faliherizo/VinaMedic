package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.EvenementNonPrisEnCharge;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.SejourAutrePatient;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.SejourInconnu;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.StatutResultatNonPrisEnCharge;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageOru;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ReceptionResultats;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatRecuVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.RepertoireSejours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourRefVue;

import java.util.Optional;

/**
 * Applique un ORU^R01 (ST-01 bis, règles 4, 7 et 8) : rapprochement du patient, vérification du séjour, puis remise de chaque
 * résultat au laboratoire, qui le traduit et le versionne. Un refus annule tout le message (unité de travail, ADR 0012).
 */
public class TraitementOruGestionnaire {

    private final RapprochementPatientGestionnaire rapprochement;
    private final RepertoireSejours sejours;
    private final ReceptionResultats resultats;

    public TraitementOruGestionnaire(RapprochementPatientGestionnaire rapprochement, RepertoireSejours sejours,
                                     ReceptionResultats resultats) {
        this.rapprochement = rapprochement;
        this.sejours = sejours;
        this.resultats = resultats;
    }

    public StatutMessage appliquer(Connecteur connecteur, MessageOru message) {
        if (!"R01".equals(message.evenement())) {
            throw new EvenementNonPrisEnCharge();
        }
        String patient = rapprochement.rapprocher(connecteur, message.patient());
        Optional<String> sejour = message.numeroVisite().map(numero -> sejour(connecteur, numero, patient));
        for (MessageOru.Demande demande : message.demandes()) {
            resultats.recevoir(connecteur.locataire(), new ResultatRecuVue(patient, sejour,
                    connecteur.parametres().systemeSource(), demande.identifiant(), statut(demande.statut()),
                    demande.codeSpecimen(), demande.preleveLe(), demande.observations().stream()
                    .map(observation -> new ResultatRecuVue.Observation(observation.code(), observation.valeur()))
                    .toList()));
        }
        return StatutMessage.TRAITE;
    }

    private String sejour(Connecteur connecteur, String numero, String patient) {
        SejourRefVue trouve = sejours.parNumero(connecteur.locataire(), connecteur.parametres().installation().toString(),
                numero).orElseThrow(SejourInconnu::new);
        if (!trouve.patientId().toString().equals(patient)) {
            throw new SejourAutrePatient();
        }
        return trouve.id().toString();
    }

    /** Table HL7 0123 (constante du protocole) vers le statut publié par le laboratoire. */
    static String statut(String hl7) {
        return switch (hl7) {
            case "P" -> "PRELIMINAIRE";
            case "F" -> "FINAL";
            case "C" -> "CORRIGE";
            default -> throw new StatutResultatNonPrisEnCharge();
        };
    }
}
