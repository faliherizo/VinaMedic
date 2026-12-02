package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/**
 * Types de rapport du catalogue (EF-07) : chacun est une stratégie du code (une source de calcul), jamais une donnée métier figée
 * (ADR 0005, ADR 0055) ; un type nouveau s'ajoute par une source de plus.
 */
public enum TypeRapport {
    CONSOMMATION,
    ALERTES,
    INTERVENTIONS,
    RESISTANCE,
    CORRELATION;

    public static final String INCONNU = "rapport.type.inconnu";

    public static TypeRapport lire(String nom) {
        return Arrays.stream(values()).filter(type -> type.name().equals(nom)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("type", INCONNU));
    }
}
