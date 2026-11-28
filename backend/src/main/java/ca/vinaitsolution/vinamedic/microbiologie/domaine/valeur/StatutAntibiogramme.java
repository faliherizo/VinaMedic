package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/**
 * Statut d'une version : celui du résultat transmis (table HL7 0123 : P, F, C, constantes du protocole), ou {@code RETIRE} quand
 * une culture définitive ne déclare plus l'isolat (ADR 0043) ; seuls les trois premiers se lisent d'un message.
 */
public enum StatutAntibiogramme {
    PRELIMINAIRE, FINAL, CORRIGE, RETIRE;

    public static final String INVALIDE = "microbiologie.antibiogramme.statut-invalide";

    /** Statut transmis en type neutre ; un texte inconnu est refusé par un code stable. */
    public static StatutAntibiogramme lire(String texte) {
        return Arrays.stream(values()).filter(statut -> statut != RETIRE && statut.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("statut", INVALIDE));
    }

    public boolean estDefinitif() {
        return this != PRELIMINAIRE;
    }
}
