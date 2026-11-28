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
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ReceptionAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammesRecusVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.RepertoireSejours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourRefVue;

import java.util.Optional;

/**
 * Applique un ORU^R01 (ST-01 bis, règles 4, 7 et 8 ; VM-05) : rapprochement du patient, vérification du séjour, puis remise de
 * chaque résultat au laboratoire, qui le traduit et le versionne, et de ses OBX à la microbiologie, qui en tire les antibiogrammes.
 * Un refus annule tout le message (unité de travail, ADR 0012).
 */
public class TraitementOruGestionnaire {

    private final RapprochementPatientGestionnaire rapprochement;
    private final RepertoireSejours sejours;
    private final ReceptionResultats resultats;
    private final ReceptionAntibiogrammes antibiogrammes;

    public TraitementOruGestionnaire(RapprochementPatientGestionnaire rapprochement, RepertoireSejours sejours,
                                     ReceptionResultats resultats, ReceptionAntibiogrammes antibiogrammes) {
        this.rapprochement = rapprochement;
        this.sejours = sejours;
        this.resultats = resultats;
        this.antibiogrammes = antibiogrammes;
    }

    public StatutMessage appliquer(Connecteur connecteur, MessageOru message) {
        if (!"R01".equals(message.evenement())) {
            throw new EvenementNonPrisEnCharge();
        }
        String patient = rapprochement.rapprocher(connecteur, message.patient());
        Optional<String> sejour = message.numeroVisite().map(numero -> sejour(connecteur, numero, patient));
        for (MessageOru.Demande demande : message.demandes()) {
            String statut = statut(demande.statut());
            resultats.recevoir(connecteur.locataire(), resultat(connecteur, new Rapproche(patient, sejour), demande, statut));
            antibiogrammes.recevoir(connecteur.locataire(), antibiogrammes(connecteur, demande, statut));
        }
        return StatutMessage.TRAITE;
    }

    /** Patient et séjour déjà rapprochés. */
    private record Rapproche(String patient, Optional<String> sejour) {
    }

    /** Résultat remis au laboratoire : OBX valuées avec leur unité, code d'analyse (OBR-4.1) et parent d'un OBR enfant (VM-08). */
    private static ResultatRecuVue resultat(Connecteur connecteur, Rapproche rapproche, MessageOru.Demande demande, String statut) {
        return new ResultatRecuVue(rapproche.patient(), rapproche.sejour(), connecteur.parametres().systemeSource(),
                demande.identifiant(), statut, demande.codeSpecimen(), demande.preleveLe(), demande.observations().stream()
                .filter(observation -> !observation.valeur().isEmpty())
                .map(observation -> new ResultatRecuVue.Observation(observation.code(), observation.valeur(),
                        observation.detail().unite()))
                .toList(), new ResultatRecuVue.Demande(demande.codeAnalyse(), demande.parent().map(MessageOru.Parent::identifiant)));
    }

    private static AntibiogrammesRecusVue antibiogrammes(Connecteur connecteur, MessageOru.Demande demande, String statut) {
        return new AntibiogrammesRecusVue(connecteur.parametres().systemeSource(), demande.identifiant(), statut,
                connecteur.parametres().installation().toString(), demande.observations().stream()
                .map(observation -> new AntibiogrammesRecusVue.Observation(observation.code(),
                        observation.detail().sousIdentifiant(), observation.valeur(), observation.detail().unite(),
                        observation.detail().interpretation(), observation.detail().methode())).toList(),
                demande.parent().map(parent -> new AntibiogrammesRecusVue.Parent(parent.identifiant(), parent.isolat(),
                        parent.codeOrganisme())));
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
