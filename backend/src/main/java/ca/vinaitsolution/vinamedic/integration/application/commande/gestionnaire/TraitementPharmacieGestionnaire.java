package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.DoseNonPriseEnCharge;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.EvenementNonPrisEnCharge;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.SejourAutrePatient;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.SejourInconnu;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageAdministration;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageOrdonnance;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.parcours.application.port.RepertoireSejours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourRefVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReceptionAdministrations;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationRecueVue;

import java.util.Map;
import java.util.Optional;

/**
 * Applique un message de pharmacie (VM-04) : RAS^O17 → rapprochement de l'usager (jamais inscrit : inconnu, le message est en quarantaine), séjour (PV1-19, à défaut celui en cours à
 * l'instant administré), puis remise de chaque dose à la pharmacie, qui la traduit et l'ajoute à l'historique ; RDE^O11 et
 * RDS^O13 sont acceptés sans effet. Un refus annule tout le message (unité de travail, ADR 0012).
 */
public class TraitementPharmacieGestionnaire {

    /** Table HL7 0206 (constante du protocole) : action sur la dose → action de l'historique de la pharmacie. */
    static final Map<String, String> ACTIONS = Map.of("", "AJOUT", "A", "AJOUT", "U", "REMPLACEMENT", "D", "ANNULATION");
    /** Table HL7 0322 (constante du protocole) : statut d'achèvement → la dose a-t-elle été donnée ? */
    static final Map<String, Boolean> STATUTS = Map.of("", true, "CP", true, "PA", true, "RE", false, "NA", false);
    private static final Map<String, String> EVENEMENTS = Map.of("RAS", "O17", "RDE", "O11", "RDS", "O13");

    private final RapprochementPatientGestionnaire rapprochement;
    private final RepertoireSejours sejours;
    private final ReceptionAdministrations administrations;

    public TraitementPharmacieGestionnaire(RapprochementPatientGestionnaire rapprochement, RepertoireSejours sejours,
                                           ReceptionAdministrations administrations) {
        this.rapprochement = rapprochement;
        this.sejours = sejours;
        this.administrations = administrations;
    }

    public StatutMessage appliquer(Connecteur connecteur, MessageOrdonnance message) {
        exigerEvenement(message.type(), message.evenement());
        return StatutMessage.SANS_EFFET;
    }

    public StatutMessage appliquer(Connecteur connecteur, MessageAdministration message) {
        exigerEvenement("RAS", message.evenement());
        String patient = rapprochement.exigerConnu(connecteur, message.patient());
        Optional<String> visite = message.numeroVisite().map(numero -> sejour(connecteur, numero, patient));
        boolean estEnregistree = false;
        for (MessageAdministration.Dose dose : message.doses()) {
            Optional<String> sejour = visite.or(() -> sejours.enCoursLe(connecteur.locataire(), patient, dose.administreeLe())
                    .map(trouve -> trouve.id().toString()));
            estEnregistree |= administrations.recevoir(connecteur.locataire(),
                    recue(new Porteur(connecteur.parametres().systemeSource(), message.controle(), patient, sejour), dose));
        }
        return estEnregistree ? StatutMessage.TRAITE : StatutMessage.SANS_EFFET;
    }

    /** Ce que le message et son rapprochement apportent à chacune de ses doses. */
    private record Porteur(String systemeSource, String controle, String patient, Optional<String> sejour) {
    }

    private static AdministrationRecueVue recue(Porteur porteur, MessageAdministration.Dose dose) {
        String action = Optional.ofNullable(ACTIONS.get(dose.action())).orElseThrow(DoseNonPriseEnCharge::action);
        boolean estAdministree = Optional.ofNullable(STATUTS.get(dose.statut())).orElseThrow(DoseNonPriseEnCharge::statut);
        MessageAdministration.Produit produit = dose.produit();
        return new AdministrationRecueVue(porteur.patient(), porteur.sejour(), new AdministrationRecueVue.Source(
                porteur.systemeSource(), dose.identifiant(), porteur.controle()), action, estAdministree,
                new AdministrationRecueVue.Dose(produit.codeMedicament(), produit.quantite(), produit.codeUnite(),
                        produit.codeVoie()), dose.administreeLe(), dose.frequence(), dose.ordonnance());
    }

    private String sejour(Connecteur connecteur, String numero, String patient) {
        SejourRefVue trouve = sejours.parNumero(connecteur.locataire(), connecteur.parametres().installation().toString(),
                numero).orElseThrow(SejourInconnu::new);
        if (!trouve.patientId().toString().equals(patient)) {
            throw new SejourAutrePatient();
        }
        return trouve.id().toString();
    }

    private static void exigerEvenement(String type, String evenement) {
        if (!evenement.equals(EVENEMENTS.get(type))) {
            throw new EvenementNonPrisEnCharge();
        }
    }
}
