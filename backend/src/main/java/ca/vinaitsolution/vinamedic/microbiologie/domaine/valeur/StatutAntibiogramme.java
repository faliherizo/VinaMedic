package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/** Statut du résultat transmis avec l'antibiogramme (table HL7 0123 : P, F, C), constante du protocole. */
public enum StatutAntibiogramme {
    PRELIMINAIRE, FINAL, CORRIGE;

    public static final String INVALIDE = "microbiologie.antibiogramme.statut-invalide";

    /** Statut transmis en type neutre ; un texte inconnu est refusé par un code stable. */
    public static StatutAntibiogramme lire(String texte) {
        return Arrays.stream(values()).filter(statut -> statut.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("statut", INVALIDE));
    }

    public boolean estDefinitif() {
        return this != PRELIMINAIRE;
    }
}
