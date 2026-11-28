package ca.vinaitsolution.vinamedic.integration.domaine.exception;

/**
 * Événement HL7 que ce type de message ne traite pas (ADT, ORU ou pharmacie). Aucune configuration du tenant ne le ferait prendre
 * en charge et un rejeu du même contenu échouerait toujours : refus du contenu, non proposé au rejeu depuis l'écran (VM-04b, R3).
 */
public class EvenementNonPrisEnCharge extends RefusDuContenu {

    public static final String CODE = "integration.evenement-non-pris-en-charge";

    public EvenementNonPrisEnCharge() {
        super(CODE);
    }
}
